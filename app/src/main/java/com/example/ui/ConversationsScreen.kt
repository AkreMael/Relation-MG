package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveChatTracker
import com.example.data.AssistantAdminMessageKind
import com.example.data.AssistantMessage
import com.example.data.AssistantSenderRole
import com.example.data.AssistantThread
import com.example.data.BoostAdPlatform
import com.example.data.BoostRequestDoc
import com.example.data.BoostRequestStatus
import com.example.data.BoutiqueCategory
import com.example.data.Conversation
import com.example.data.ModerationStatus
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnershipPayment
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipRequest
import com.example.data.PartnershipRequestStatus
import com.example.data.PaymentDossierTypes
import com.example.data.formatAmountWithCfa
import com.example.data.isValidMandatoryBoostFinalUrl
import com.example.ui.components.BackPillButton
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.theme.LocalRelationColors
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ConversationsScreen(
    currentUserId: String,
    conversationsState: StreamUiState<List<Conversation>>,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onHideConversation: (Conversation) -> Unit = {},
    assistantThread: AssistantThread? = null,
    assistantMessages: List<AssistantMessage> = emptyList(),
    isSendingAssistantMessage: Boolean = false,
    onSendAssistantMessage: (String) -> Unit = {},
    onSelectBoutiqueCategory: (BoutiqueCategory) -> Unit = {},
    onOpenPersonalInfoSelfForm: () -> Unit = {},
    onOpenPersonalInfoRelativeForm: () -> Unit = {},
    onOpenProfessionalStudyForm: () -> Unit = {},
    onOpenPartnershipForm: (PartnerActivityType) -> Unit = {},
    onOpenPartnershipWelcome: () -> Unit = {},
    onOpenPartnerSpace: () -> Unit = {},
    hasPartnerSpace: Boolean = false,
    onOpenIdentityVerification: () -> Unit = {},
    isSelfWorkerOnlineConfirmed: Boolean = false,
    isSelfWorkerPendingValidation: Boolean = false,
    onViewMyOnlineProfile: () -> Unit = {},
    initialAssistantOpen: Boolean = false,
    unreadAssistantCount: Int = 0,
    openAssistantTrigger: Int = 0,
    onAssistantOpened: () -> Unit = {},
    onDeleteConversation: (Conversation) -> Unit = {},
    onDeleteAssistantMessage: (String) -> Unit = {},
    onDeleteAssistantThread: () -> Unit = {},
    myBoostRequests: List<BoostRequestDoc> = emptyList(),
    onOpenExternalUrl: (String) -> Unit = {},
    myPartnerPayments: List<PartnershipPayment> = emptyList(),
    myPartnerSpaces: List<PartnerSpace> = emptyList(),
    myPartnerRequests: List<PartnershipRequest> = emptyList(),
    myPartnerPublications: List<PartnerPublication> = emptyList(),
    onEditPaymentDossier: (AssistantMessage) -> Unit = {},
    onRetryPaymentDossier: (AssistantMessage) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    var isAssistantOpen by rememberSaveable { mutableStateOf(initialAssistantOpen || openAssistantTrigger > 0) }
    var showSelfAlreadyOnlineDialog by remember { mutableStateOf(false) }
    var conversationPendingDelete by remember { mutableStateOf<Conversation?>(null) }
    var showDeleteAssistantThreadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openAssistantTrigger) {
        if (openAssistantTrigger > 0) {
            isAssistantOpen = true
        }
    }

    LaunchedEffect(isAssistantOpen, assistantMessages.size, unreadAssistantCount) {
        if (isAssistantOpen) {
            onAssistantOpened()
        }
    }

    DisposableEffect(isAssistantOpen) {
        ActiveChatTracker.isAssistantOpen = isAssistantOpen
        onDispose {
            ActiveChatTracker.isAssistantOpen = false
        }
    }

    BackHandler(enabled = isAssistantOpen) {
        isAssistantOpen = false
    }

    val useNightBlueAssistantBackdrop = isAssistantOpen

    PageContainer(
        bottomBackdropRes = if (useNightBlueAssistantBackdrop) {
            R.drawable.bg_orange_form
        } else {
            R.drawable.bg_orange_menu
        },
        bottomBackdropAlpha = if (useNightBlueAssistantBackdrop) 0.24f else 0.34f,
        bottomBackdropOverlayBottomAlpha = if (useNightBlueAssistantBackdrop) 0.28f else 0.16f,
        bottomBackdropHeightFraction = if (useNightBlueAssistantBackdrop) 0.46f else 0.52f,
        backdropStyle = if (useNightBlueAssistantBackdrop) {
            PageBackdropStyle.NIGHT_BLUE_FORM
        } else {
            PageBackdropStyle.DEFAULT_ORANGE
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactWidth = maxWidth < 365.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 18.dp)
                    .padding(top = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BackPillButton(
                        onClick = {
                            if (isAssistantOpen) {
                                isAssistantOpen = false
                            } else {
                                onBack()
                            }
                        },
                        compact = isCompactWidth
                    )

                    if (!isAssistantOpen) {
                        AssistantFilant225Button(
                            onClick = { isAssistantOpen = true },
                            compact = isCompactWidth,
                            unreadCount = unreadAssistantCount,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("inbox_assistant_filant225_button")
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.pureWhite.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.assistant_filant225_header_title),
                                    color = colors.pureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp
                                    )
                                )
                            }
                        }
                        if (assistantMessages.isNotEmpty()) {
                            IconButton(
                                onClick = { showDeleteAssistantThreadDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.pureWhite.copy(alpha = 0.16f))
                                    .testTag("assistant_delete_thread_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isAssistantOpen) {
                    Filant225AssistantPane(
                        assistantMessages = assistantMessages,
                        isSendingMessage = isSendingAssistantMessage,
                        onSendMessage = onSendAssistantMessage,
                        onSelectBoutiqueCategory = onSelectBoutiqueCategory,
                        onClickPersonalInfoSelf = {
                            if (isSelfWorkerOnlineConfirmed) {
                                showSelfAlreadyOnlineDialog = true
                            } else {
                                onOpenPersonalInfoSelfForm()
                            }
                        },
                        onClickPersonalInfoRelative = onOpenPersonalInfoRelativeForm,
                        onClickProfessionalStudy = onOpenProfessionalStudyForm,
                        onSelectPartnerType = onOpenPartnershipForm,
                        onClickPartnerSpace = onOpenPartnerSpace,
                        hasPartnerSpace = hasPartnerSpace,
                        onClickIdentityVerification = onOpenIdentityVerification,
                        isSelfWorkerOnlineConfirmed = isSelfWorkerOnlineConfirmed,
                        isSelfWorkerPendingValidation = isSelfWorkerPendingValidation,
                        onOpenPartnershipWelcome = onOpenPartnershipWelcome,
                        onDeleteMessage = onDeleteAssistantMessage,
                        myBoostRequests = myBoostRequests,
                        onOpenExternalUrl = onOpenExternalUrl,
                        myPartnerPayments = myPartnerPayments,
                        myPartnerSpaces = myPartnerSpaces,
                        myPartnerRequests = myPartnerRequests,
                        myPartnerPublications = myPartnerPublications,
                        onEditPaymentDossier = onEditPaymentDossier,
                        onRetryPaymentDossier = onRetryPaymentDossier,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("assistant_filant225_pane")
                    )
                } else {
                    Text(
                        text = stringResource(R.string.msg_inbox_title),
                        color = colors.pureWhite,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    when (conversationsState) {
                        is StreamUiState.Loading -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                AssistantPinnedInboxCard(
                                    thread = assistantThread,
                                    unreadCount = unreadAssistantCount,
                                    onClick = { isAssistantOpen = true }
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    CircularProgressIndicator(color = colors.pureWhite)
                                }
                            }
                        }
                        is StreamUiState.Error -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                AssistantPinnedInboxCard(
                                    thread = assistantThread,
                                    unreadCount = unreadAssistantCount,
                                    onClick = { isAssistantOpen = true }
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = colors.pureWhite,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = conversationsState.message,
                                            color = colors.errorText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                        is StreamUiState.Success -> {
                            val conversations = conversationsState.data
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 32.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                item(key = "pinned_assistant_filant225") {
                                    AssistantPinnedInboxCard(
                                        thread = assistantThread,
                                        unreadCount = unreadAssistantCount,
                                        onClick = { isAssistantOpen = true }
                                    )
                                }
                                if (conversations.isEmpty()) {
                                    item(key = "msg_inbox_empty_card") {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = colors.pureWhite,
                                            shadowElevation = 4.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = stringResource(R.string.msg_inbox_empty),
                                                color = colors.cardSubtitle,
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                modifier = Modifier.padding(24.dp)
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = conversations,
                                        key = { "${it.id}_${it.visibilityFingerprint()}" }
                                    ) { conversation ->
                                        SwipeableConversationItem(
                                            conversation = conversation,
                                            currentUserId = currentUserId,
                                            onOpen = { onOpenConversation(conversation.id) },
                                            onHide = { onHideConversation(conversation) },
                                            onDeleteClick = { conversationPendingDelete = conversation }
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

    if (showSelfAlreadyOnlineDialog) {
        AlertDialog(
            onDismissRequest = { showSelfAlreadyOnlineDialog = false },
            containerColor = colors.pureWhite,
            titleContentColor = colors.inkBlack,
            textContentColor = colors.inkBlack,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.greenPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.worker_self_already_online),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            },
            text = {
                Text(
                    text = stringResource(R.string.worker_self_already_online_dialog_message),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSelfAlreadyOnlineDialog = false
                        onViewMyOnlineProfile()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("assistant_self_view_online_button")
                ) {
                    Text(
                        text = stringResource(R.string.worker_self_view_online_cta),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSelfAlreadyOnlineDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.apercu_detail_close),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            modifier = Modifier.testTag("assistant_self_already_online_dialog")
        )
    }

    conversationPendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.chat_delete_conversation_title),
            message = stringResource(R.string.chat_delete_conversation_message),
            onConfirm = {
                conversationPendingDelete = null
                onDeleteConversation(target)
            },
            onDismiss = { conversationPendingDelete = null },
            dialogTag = "conversation_delete_dialog"
        )
    }

    if (showDeleteAssistantThreadDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.assistant_delete_thread_title),
            message = stringResource(R.string.assistant_delete_thread_message),
            onConfirm = {
                showDeleteAssistantThreadDialog = false
                onDeleteAssistantThread()
            },
            onDismiss = { showDeleteAssistantThreadDialog = false },
            dialogTag = "assistant_delete_thread_dialog"
        )
    }
}

@Composable
private fun AssistantPinnedInboxCard(
    thread: AssistantThread?,
    unreadCount: Int,
    onClick: () -> Unit
) {
    val colors = LocalRelationColors.current
    val dateFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE) }
    val timeText = remember(thread?.updatedAt, thread?.createdAt) {
        val ts = thread?.updatedAt ?: thread?.createdAt
        if (ts != null) dateFormat.format(ts.toDate()) else ""
    }
    val preview = thread?.lastMessageText?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.assistant_filant225_card_default_preview)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.pureWhite,
        border = BorderStroke(
            width = if (unreadCount > 0) 2.dp else 1.4.dp,
            color = if (unreadCount > 0) colors.greenPrimary else colors.boutiqueNavy.copy(alpha = 0.28f)
        ),
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp)
            .testTag("inbox_pinned_assistant_card")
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
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.boutiqueNavy)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = stringResource(R.string.cd_assistant_filant225),
                    tint = colors.pureWhite,
                    modifier = Modifier.size(24.dp)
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
                        text = stringResource(R.string.assistant_filant225_header_title),
                        color = colors.inkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        ),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.boutiqueBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = stringResource(R.string.assistant_filant225_header_badge),
                            color = colors.boutiqueBlue,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = preview,
                    color = if (unreadCount > 0) colors.inkBlack else colors.cardSubtitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.5.sp
                    )
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (timeText.isNotEmpty()) {
                    Text(
                        text = timeText,
                        color = colors.cardSubtitle,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (unreadCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = colors.greenPrimary
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantFilant225Button(
    onClick: () -> Unit,
    compact: Boolean,
    unreadCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.boutiqueNavy,
            border = BorderStroke(1.2.dp, colors.pureWhite),
            shadowElevation = 4.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp),
                modifier = Modifier.padding(
                    horizontal = if (compact) 10.dp else 13.dp,
                    vertical = 6.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = stringResource(R.string.cd_assistant_filant225),
                    tint = colors.pureWhite,
                    modifier = Modifier.size(if (compact) 16.dp else 17.dp)
                )
                Text(
                    text = stringResource(R.string.assistant_filant225_button),
                    color = colors.pureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (compact) 11.5.sp else 12.5.sp
                    )
                )
                if (unreadCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = colors.greenPrimary
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Filant225AssistantScreen(
    assistantMessages: List<AssistantMessage>,
    isSendingAssistantMessage: Boolean = false,
    onBack: () -> Unit,
    onSendAssistantMessage: (String) -> Unit,
    onSelectBoutiqueCategory: (BoutiqueCategory) -> Unit,
    onOpenPersonalInfoSelfForm: () -> Unit,
    onOpenPersonalInfoRelativeForm: () -> Unit,
    onOpenProfessionalStudyForm: () -> Unit,
    onOpenPartnershipForm: (PartnerActivityType) -> Unit,
    onOpenPartnershipWelcome: () -> Unit,
    onOpenPartnerSpace: () -> Unit,
    hasPartnerSpace: Boolean,
    onOpenIdentityVerification: () -> Unit,
    isSelfWorkerOnlineConfirmed: Boolean,
    isSelfWorkerPendingValidation: Boolean,
    onViewMyOnlineProfile: () -> Unit,
    onAssistantOpened: () -> Unit = {},
    onDeleteAssistantMessage: (String) -> Unit = {},
    onDeleteAssistantThread: () -> Unit = {},
    myBoostRequests: List<BoostRequestDoc> = emptyList(),
    onOpenExternalUrl: (String) -> Unit = {},
    myPartnerPayments: List<PartnershipPayment> = emptyList(),
    myPartnerSpaces: List<PartnerSpace> = emptyList(),
    myPartnerRequests: List<PartnershipRequest> = emptyList(),
    myPartnerPublications: List<PartnerPublication> = emptyList(),
    onEditPaymentDossier: (AssistantMessage) -> Unit = {},
    onRetryPaymentDossier: (AssistantMessage) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    var showSelfAlreadyOnlineDialog by remember { mutableStateOf(false) }
    var showDeleteAssistantThreadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(assistantMessages.size) {
        onAssistantOpened()
    }

    DisposableEffect(Unit) {
        ActiveChatTracker.isAssistantOpen = true
        onDispose {
            ActiveChatTracker.isAssistantOpen = false
        }
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.24f,
        bottomBackdropOverlayBottomAlpha = 0.28f,
        bottomBackdropHeightFraction = 0.46f,
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactWidth = maxWidth < 365.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 18.dp)
                    .padding(top = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BackPillButton(
                        onClick = onBack,
                        compact = isCompactWidth
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.pureWhite.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = colors.pureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.assistant_filant225_header_title),
                                color = colors.pureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp
                                )
                            )
                        }
                    }
                    if (assistantMessages.isNotEmpty()) {
                        IconButton(
                            onClick = { showDeleteAssistantThreadDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.pureWhite.copy(alpha = 0.16f))
                                .testTag("assistant_delete_thread_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = colors.pureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Filant225AssistantPane(
                    assistantMessages = assistantMessages,
                    isSendingMessage = isSendingAssistantMessage,
                    onSendMessage = onSendAssistantMessage,
                    onSelectBoutiqueCategory = onSelectBoutiqueCategory,
                    onClickPersonalInfoSelf = {
                        if (isSelfWorkerOnlineConfirmed) {
                            showSelfAlreadyOnlineDialog = true
                        } else {
                            onOpenPersonalInfoSelfForm()
                        }
                    },
                    onClickPersonalInfoRelative = onOpenPersonalInfoRelativeForm,
                    onClickProfessionalStudy = onOpenProfessionalStudyForm,
                    onSelectPartnerType = onOpenPartnershipForm,
                    onClickPartnerSpace = onOpenPartnerSpace,
                    hasPartnerSpace = hasPartnerSpace,
                    onClickIdentityVerification = onOpenIdentityVerification,
                    isSelfWorkerOnlineConfirmed = isSelfWorkerOnlineConfirmed,
                    isSelfWorkerPendingValidation = isSelfWorkerPendingValidation,
                    onOpenPartnershipWelcome = onOpenPartnershipWelcome,
                    onDeleteMessage = onDeleteAssistantMessage,
                    myBoostRequests = myBoostRequests,
                    onOpenExternalUrl = onOpenExternalUrl,
                    myPartnerPayments = myPartnerPayments,
                    myPartnerSpaces = myPartnerSpaces,
                    myPartnerRequests = myPartnerRequests,
                    myPartnerPublications = myPartnerPublications,
                    onEditPaymentDossier = onEditPaymentDossier,
                    onRetryPaymentDossier = onRetryPaymentDossier,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("assistant_filant225_pane")
                )
            }
        }
    }

    if (showSelfAlreadyOnlineDialog) {
        AlertDialog(
            onDismissRequest = { showSelfAlreadyOnlineDialog = false },
            containerColor = colors.pureWhite,
            titleContentColor = colors.inkBlack,
            textContentColor = colors.inkBlack,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.greenPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.worker_self_already_online),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            },
            text = {
                Text(
                    text = stringResource(R.string.worker_self_already_online_dialog_message),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSelfAlreadyOnlineDialog = false
                        onViewMyOnlineProfile()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("assistant_self_view_online_button")
                ) {
                    Text(
                        text = stringResource(R.string.worker_self_view_online_cta),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSelfAlreadyOnlineDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.apercu_detail_close),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            modifier = Modifier.testTag("assistant_self_already_online_dialog")
        )
    }

    if (showDeleteAssistantThreadDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.assistant_delete_thread_title),
            message = stringResource(R.string.assistant_delete_thread_message),
            onConfirm = {
                showDeleteAssistantThreadDialog = false
                onDeleteAssistantThread()
            },
            onDismiss = { showDeleteAssistantThreadDialog = false },
            dialogTag = "assistant_delete_thread_dialog"
        )
    }
}

@Composable
private fun Filant225AssistantPane(
    assistantMessages: List<AssistantMessage>,
    isSendingMessage: Boolean,
    onSendMessage: (String) -> Unit,
    onSelectBoutiqueCategory: (BoutiqueCategory) -> Unit,
    onClickPersonalInfoSelf: () -> Unit,
    onClickPersonalInfoRelative: () -> Unit,
    onClickProfessionalStudy: () -> Unit,
    onSelectPartnerType: (PartnerActivityType) -> Unit,
    onClickPartnerSpace: () -> Unit,
    hasPartnerSpace: Boolean,
    onClickIdentityVerification: () -> Unit,
    isSelfWorkerOnlineConfirmed: Boolean,
    isSelfWorkerPendingValidation: Boolean,
    onOpenPartnershipWelcome: () -> Unit = {},
    onDeleteMessage: (String) -> Unit = {},
    myBoostRequests: List<BoostRequestDoc> = emptyList(),
    onOpenExternalUrl: (String) -> Unit = {},
    myPartnerPayments: List<PartnershipPayment> = emptyList(),
    myPartnerSpaces: List<PartnerSpace> = emptyList(),
    myPartnerRequests: List<PartnershipRequest> = emptyList(),
    myPartnerPublications: List<PartnerPublication> = emptyList(),
    onEditPaymentDossier: (AssistantMessage) -> Unit = {},
    onRetryPaymentDossier: (AssistantMessage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val listState = rememberLazyListState()
    var draftMessage by rememberSaveable { mutableStateOf("") }
    var isShortcutsExpanded by rememberSaveable { mutableStateOf(true) }
    var isBoutiqueCategoriesExpanded by rememberSaveable { mutableStateOf(false) }
    var isPartnershipTypesExpanded by rememberSaveable { mutableStateOf(false) }
    var messagePendingDelete by remember { mutableStateOf<AssistantMessage?>(null) }
    var trackingBoostRequest by remember { mutableStateOf<BoostRequestDoc?>(null) }

    val boutiqueCategoryEntries = listOf(
        Triple(
            BoutiqueCategory.AFFICHES,
            stringResource(R.string.boutique_cat_affiches),
            "150 F CFA · max 2 images"
        ),
        Triple(
            BoutiqueCategory.LOCATION,
            stringResource(R.string.boutique_cat_location),
            "150 F CFA · max 2 photos"
        ),
        Triple(
            BoutiqueCategory.VENTE,
            stringResource(R.string.boutique_cat_vente),
            "150 F CFA · max 2 photos"
        ),
        Triple(
            BoutiqueCategory.IMMOBILIER,
            stringResource(R.string.assistant_filant225_cat_immobilier_full),
            "À louer / À vendre · 150 F CFA"
        ),
        Triple(
            BoutiqueCategory.RESIDENCE,
            stringResource(R.string.boutique_cat_residence),
            "Passage, Nue nuit, Journée · 150 F CFA"
        ),
        Triple(
            BoutiqueCategory.HOTEL,
            stringResource(R.string.boutique_cat_hotel),
            "150 F CFA · max 3 photos"
        ),
        Triple(
            BoutiqueCategory.RESTAURANT,
            stringResource(R.string.boutique_cat_restaurant),
            "150 F CFA · max 3 photos"
        )
    )

    LaunchedEffect(assistantMessages.size) {
        if (assistantMessages.isNotEmpty()) {
            val totalItems = 3 + assistantMessages.size
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("assistant_messages_list")
        ) {
            item(key = "assistant_welcome") {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 18.dp
                    ),
                    color = colors.pureWhite,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_welcome_bubble")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.boutiqueNavy)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.assistant_filant225_header_title),
                                color = colors.boutiqueNavy,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                        Text(
                            text = stringResource(R.string.assistant_filant225_welcome),
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            item(key = "assistant_shortcuts_header") {
                Surface(
                    onClick = { isShortcutsExpanded = !isShortcutsExpanded },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.pureWhite.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("assistant_shortcuts_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.assistant_filant225_shortcuts_toggle),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
                            )
                        )
                        Icon(
                            imageVector = if (isShortcutsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            item(key = "assistant_choices") {
                AnimatedVisibility(
                    visible = isShortcutsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assistant_choices_container")
                    ) {
                    // 1. Boutique de publication (with all categories)
                    AssistantChoiceCard(
                        icon = Icons.Rounded.Storefront,
                        title = stringResource(R.string.assistant_filant225_choice_boutique),
                        isExpandable = true,
                        isExpanded = isBoutiqueCategoriesExpanded,
                        onClick = { isBoutiqueCategoriesExpanded = !isBoutiqueCategoriesExpanded },
                        testTag = "assistant_choice_boutique"
                    )

                    AnimatedVisibility(
                        visible = isBoutiqueCategoriesExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.pureWhite.copy(alpha = 0.96f),
                            border = BorderStroke(1.2.dp, colors.fieldBorderFocus.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assistant_boutique_categories_list")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.assistant_filant225_boutique_pick_category),
                                    color = colors.boutiqueNavy,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                )
                                boutiqueCategoryEntries.forEach { (category, label, subtitle) ->
                                    Surface(
                                        onClick = { onSelectBoutiqueCategory(category) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.fieldWhitePressed,
                                        border = BorderStroke(1.dp, colors.fieldBorderDefault),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("assistant_boutique_cat_${category.firestoreValue}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = label,
                                                    color = colors.inkBlack,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.5.sp
                                                    )
                                                )
                                                Text(
                                                    text = subtitle,
                                                    color = colors.cardSubtitle,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp
                                                    )
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = colors.boutiqueBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Informations personnelles (Me mettre en ligne)
                    AssistantChoiceCard(
                        icon = if (isSelfWorkerOnlineConfirmed) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                        iconTint = if (isSelfWorkerOnlineConfirmed) colors.greenPrimary else colors.boutiqueBlue,
                        title = stringResource(R.string.assistant_filant225_choice_personal_info),
                        badgeText = when {
                            isSelfWorkerOnlineConfirmed -> stringResource(R.string.worker_self_already_online)
                            isSelfWorkerPendingValidation -> stringResource(R.string.worker_self_pending_badge)
                            else -> null
                        },
                        onClick = onClickPersonalInfoSelf,
                        testTag = "assistant_choice_personal_info"
                    )

                    // 3. Mise en ligne professionnelle – Nouvelle étude
                    AssistantChoiceCard(
                        icon = Icons.Rounded.School,
                        title = stringResource(R.string.assistant_filant225_choice_professional_study),
                        onClick = onClickProfessionalStudy,
                        testTag = "assistant_choice_professional_study"
                    )

                    // 4. Mettre un proche en ligne
                    AssistantChoiceCard(
                        icon = Icons.Rounded.GroupAdd,
                        title = stringResource(R.string.assistant_filant225_choice_relative_info),
                        onClick = onClickPersonalInfoRelative,
                        testTag = "assistant_choice_relative_info"
                    )

                    // 5. Partenariat
                    AssistantChoiceCard(
                        icon = Icons.Rounded.Handshake,
                        title = stringResource(R.string.assistant_filant225_choice_partnership),
                        isExpandable = true,
                        isExpanded = isPartnershipTypesExpanded,
                        onClick = { isPartnershipTypesExpanded = !isPartnershipTypesExpanded },
                        testTag = "assistant_choice_partnership"
                    )

                    AnimatedVisibility(
                        visible = isPartnershipTypesExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.pureWhite.copy(alpha = 0.96f),
                            border = BorderStroke(1.2.dp, colors.fieldBorderFocus.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assistant_partnership_types_list")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.assistant_filant225_partnership_pick_type),
                                    color = colors.boutiqueNavy,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                )
                                PartnerActivityType.entries.forEach { activityType ->
                                    Surface(
                                        onClick = { onSelectPartnerType(activityType) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.fieldWhitePressed,
                                        border = BorderStroke(1.dp, colors.fieldBorderDefault),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("assistant_partner_type_${activityType.firestoreValue}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = activityType.title,
                                                color = colors.inkBlack,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = colors.boutiqueBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Espace partenaire (si actif)
                    if (hasPartnerSpace) {
                        AssistantChoiceCard(
                            icon = Icons.Rounded.Storefront,
                            title = stringResource(R.string.assistant_filant225_choice_partner_space),
                            onClick = onClickPartnerSpace,
                            testTag = "assistant_choice_partner_space"
                        )
                    }

                    // 7. Vérification d'identité
                    AssistantChoiceCard(
                        icon = Icons.Rounded.Badge,
                        title = stringResource(R.string.assistant_filant225_choice_identity_verification),
                        onClick = onClickIdentityVerification,
                        testTag = "assistant_choice_identity_verification"
                    )
                    }
                }
            }

            items(
                items = assistantMessages,
                key = { "assistant_thread_msg_${it.id.ifBlank { it.messageId }}" }
            ) { threadMsg ->
                AssistantThreadMessageBubble(
                    message = threadMsg,
                    myBoostRequests = myBoostRequests,
                    myPartnerPayments = myPartnerPayments,
                    myPartnerSpaces = myPartnerSpaces,
                    myPartnerRequests = myPartnerRequests,
                    myPartnerPublications = myPartnerPublications,
                    onEditPaymentDossier = onEditPaymentDossier,
                    onRetryPaymentDossier = onRetryPaymentDossier,
                    onTrackBoost = { req -> trackingBoostRequest = req },
                    onOpenExternalUrl = onOpenExternalUrl,
                    onDeleteClick = { messagePendingDelete = threadMsg }
                )
            }
        }

        // Bottom direct Admin-User message bar
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.pureWhite,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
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
                        if (draftMessage.isEmpty()) {
                            Text(
                                text = stringResource(R.string.assistant_filant225_input_placeholder),
                                color = colors.fieldPlaceholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp)
                            )
                        }
                        BasicTextField(
                            value = draftMessage,
                            onValueChange = { draftMessage = it },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            cursorBrush = SolidColor(colors.inkBlack),
                            textStyle = TextStyle(
                                color = colors.inkBlack,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assistant_input_field")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        val toSend = draftMessage.trim()
                        if (toSend.isNotEmpty() && !isSendingMessage) {
                            draftMessage = ""
                            onSendMessage(toSend)
                        }
                    },
                    enabled = !isSendingMessage && draftMessage.isNotBlank(),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite,
                        disabledContainerColor = colors.greenPrimary.copy(alpha = 0.4f),
                        disabledContentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("assistant_send_button")
                ) {
                    if (isSendingMessage) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message)
                        )
                    }
                }
            }
        }
    }

    messagePendingDelete?.let { target ->
        val msgId = target.id.ifBlank { target.messageId }
        ConfirmDeleteDialog(
            title = stringResource(R.string.assistant_delete_msg_title),
            message = stringResource(R.string.assistant_delete_msg_message),
            onConfirm = {
                messagePendingDelete = null
                if (msgId.isNotBlank()) {
                    onDeleteMessage(msgId)
                }
            },
            onDismiss = { messagePendingDelete = null },
            dialogTag = "assistant_delete_msg_dialog"
        )
    }

    trackingBoostRequest?.let { req ->
        BoostTrackingDialog(
            request = req,
            onDismiss = { trackingBoostRequest = null },
            onOpenBoostedUrl = { url ->
                trackingBoostRequest = null
                onOpenExternalUrl(url)
            }
        )
    }
}

@Composable
private fun AssistantChoiceCard(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    badgeText: String? = null,
    isExpandable: Boolean = false,
    isExpanded: Boolean = false
) {
    val colors = LocalRelationColors.current
    val tint = iconTint ?: colors.boutiqueBlue
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = colors.pureWhite,
        border = BorderStroke(1.2.dp, colors.fieldBorderDefault),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp
                    )
                )
                if (!badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = badgeText,
                        color = colors.greenPrimary,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
            Icon(
                imageVector = if (isExpandable) {
                    Icons.Rounded.KeyboardArrowDown
                } else {
                    Icons.AutoMirrored.Rounded.ArrowForward
                },
                contentDescription = null,
                tint = colors.boutiqueNavy,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AssistantThreadMessageBubble(
    message: AssistantMessage,
    myBoostRequests: List<BoostRequestDoc> = emptyList(),
    myPartnerPayments: List<PartnershipPayment> = emptyList(),
    myPartnerSpaces: List<PartnerSpace> = emptyList(),
    myPartnerRequests: List<PartnershipRequest> = emptyList(),
    myPartnerPublications: List<PartnerPublication> = emptyList(),
    onEditPaymentDossier: (AssistantMessage) -> Unit = {},
    onRetryPaymentDossier: (AssistantMessage) -> Unit = {},
    onTrackBoost: (BoostRequestDoc) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val isFromUser = message.senderRole == AssistantSenderRole.USER
    val isAnnouncement = !isFromUser && message.messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE
    val msgKey = message.id.ifBlank { message.messageId }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE) }
    val timeText = remember(message.createdAt) {
        val ts = message.createdAt
        if (ts != null) dateFormat.format(ts.toDate()) else ""
    }
    val hasPaymentDossier = !isFromUser && message.hasPaymentDossier()
    val resolvedBoostTargetId = message.paymentTargetId.ifBlank { message.boostRequestId }
    val hasBoost = resolvedBoostTargetId.isNotBlank() &&
        (message.boostRequestId.isNotBlank() ||
            message.paymentDossierType == PaymentDossierTypes.PUBLICATION_BOOST)
    val liveBoost = remember(myBoostRequests, resolvedBoostTargetId) {
        if (!hasBoost) null
        else myBoostRequests.firstOrNull {
            it.boostId == resolvedBoostTargetId || it.id == resolvedBoostTargetId
        }
    }

    if (isFromUser) {
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 4.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                color = colors.chatBubbleSentBg,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .testTag("assistant_user_msg_$msgKey")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                ) {
                    Text(
                        text = message.body,
                        color = colors.inkBlack,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    if (hasBoost) {
                        AssistantBoostActionSection(
                            message = message,
                            liveBoost = liveBoost,
                            msgKey = msgKey,
                            onTrackBoost = onTrackBoost,
                            onOpenExternalUrl = onOpenExternalUrl,
                            modifier = Modifier.padding(end = 8.dp, top = 4.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (timeText.isNotEmpty()) {
                            Text(
                                text = timeText,
                                color = colors.cardSubtitle,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        if (msgKey.isNotBlank()) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("assistant_delete_msg_$msgKey")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = colors.errorBorder.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                color = colors.pureWhite,
                border = BorderStroke(
                    width = if (isAnnouncement) 1.8.dp else 1.2.dp,
                    color = if (isAnnouncement) colors.brandOrange else colors.boutiqueBlue.copy(alpha = 0.45f)
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .testTag("assistant_admin_msg_$msgKey")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isAnnouncement) colors.brandOrange else colors.boutiqueNavy,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isAnnouncement) Icons.Rounded.Campaign else Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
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
                                    fontSize = 10.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (timeText.isNotEmpty()) {
                                Text(
                                    text = timeText,
                                    color = colors.cardSubtitle,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (msgKey.isNotBlank()) {
                                IconButton(
                                    onClick = onDeleteClick,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("assistant_delete_msg_$msgKey")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = colors.errorBorder.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (message.title.isNotBlank()) {
                        Text(
                            text = message.title,
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp
                            )
                        )
                    }
                    Text(
                        text = message.body,
                        color = colors.inkBlack,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        )
                    )
                    if (hasPaymentDossier) {
                        AssistantPaymentDossierSection(
                            message = message,
                            msgKey = msgKey,
                            liveBoost = liveBoost,
                            myPartnerPayments = myPartnerPayments,
                            myPartnerSpaces = myPartnerSpaces,
                            myPartnerRequests = myPartnerRequests,
                            myPartnerPublications = myPartnerPublications,
                            onEditPaymentDossier = { onEditPaymentDossier(message) },
                            onRetryPaymentDossier = { onRetryPaymentDossier(message) },
                            onTrackBoost = onTrackBoost,
                            onOpenExternalUrl = onOpenExternalUrl,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    } else if (hasBoost) {
                        AssistantBoostActionSection(
                            message = message,
                            liveBoost = liveBoost,
                            msgKey = msgKey,
                            onTrackBoost = onTrackBoost,
                            onOpenExternalUrl = onOpenExternalUrl,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class PaymentDossierLiveStatus {
    REJECTED,
    RESUBMITTED,
    CONFIRMED,
    COMPLETED
}

private data class ResolvedPaymentDossierState(
    val status: PaymentDossierLiveStatus,
    val amountCfa: Long,
    val rejectionReason: String
)

@Composable
private fun AssistantPaymentDossierSection(
    message: AssistantMessage,
    msgKey: String,
    liveBoost: BoostRequestDoc?,
    myPartnerPayments: List<PartnershipPayment>,
    myPartnerSpaces: List<PartnerSpace>,
    myPartnerRequests: List<PartnershipRequest>,
    myPartnerPublications: List<PartnerPublication>,
    onEditPaymentDossier: () -> Unit,
    onRetryPaymentDossier: () -> Unit,
    onTrackBoost: (BoostRequestDoc) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val resolved = remember(
        message,
        liveBoost,
        myPartnerPayments,
        myPartnerSpaces,
        myPartnerRequests,
        myPartnerPublications
    ) {
        when (message.paymentDossierType) {
            PaymentDossierTypes.PUBLICATION_BOOST -> {
                val amount = liveBoost?.priceCfa?.takeIf { it > 0L } ?: message.paymentAmountCfa
                val reason = liveBoost?.rejectionReason?.ifBlank { message.paymentRejectionReason }
                    ?: message.paymentRejectionReason
                val status = when {
                    liveBoost == null -> PaymentDossierLiveStatus.REJECTED
                    liveBoost.status == BoostRequestStatus.PAIEMENT_REJETE -> PaymentDossierLiveStatus.REJECTED
                    liveBoost.status == BoostRequestStatus.TERMINE -> PaymentDossierLiveStatus.COMPLETED
                    liveBoost.status == BoostRequestStatus.EN_COURS ||
                        liveBoost.paymentStatus == "CONFIRME" -> PaymentDossierLiveStatus.CONFIRMED
                    else -> PaymentDossierLiveStatus.RESUBMITTED
                }
                ResolvedPaymentDossierState(
                    status = status,
                    amountCfa = amount,
                    rejectionReason = reason
                )
            }
            PaymentDossierTypes.PUBLICATION_PARTENAIRE -> {
                val pubId = message.paymentTargetId
                val livePub = myPartnerPublications.firstOrNull { it.id == pubId }
                val resolvedPayId = livePub?.paymentId?.ifBlank { message.paymentId } ?: message.paymentId
                val livePay = myPartnerPayments.firstOrNull {
                    (resolvedPayId.isNotBlank() && it.id == resolvedPayId) ||
                        (pubId.isNotBlank() && it.publicationId == pubId)
                }
                val amount = livePay?.amountCfa?.takeIf { it > 0L }
                    ?: livePub?.feeCfa?.takeIf { it > 0L }
                    ?: message.paymentAmountCfa
                val reason = livePay?.rejectionReason?.ifBlank { livePub?.rejectionReason.orEmpty() }
                    ?.ifBlank { message.paymentRejectionReason }
                    ?: message.paymentRejectionReason
                val rejectedValue = PartnershipPaymentStatus.REJETE.firestoreValue
                val confirmedValue = PartnershipPaymentStatus.CONFIRME.firestoreValue
                val status = when {
                    livePub == null && livePay == null -> PaymentDossierLiveStatus.REJECTED
                    livePay?.status == rejectedValue || livePub?.paymentStatus == rejectedValue ->
                        PaymentDossierLiveStatus.REJECTED
                    livePub != null && ModerationStatus.fromFirestore(
                        livePub.moderationStatus,
                        livePub.visibility
                    ) == ModerationStatus.ACCEPTEE -> PaymentDossierLiveStatus.COMPLETED
                    livePay?.status == confirmedValue || livePub?.paymentStatus == confirmedValue ->
                        PaymentDossierLiveStatus.CONFIRMED
                    else -> PaymentDossierLiveStatus.RESUBMITTED
                }
                ResolvedPaymentDossierState(
                    status = status,
                    amountCfa = amount,
                    rejectionReason = reason
                )
            }
            else -> {
                val partnerId = message.paymentPartnerId.ifBlank { message.paymentTargetId }
                val liveReq = myPartnerRequests.firstOrNull {
                    it.partnerId == partnerId || it.id == partnerId
                }
                val liveSpace = myPartnerSpaces.firstOrNull {
                    it.partnerId == partnerId || it.id == partnerId
                }
                val resolvedPayId = liveSpace?.activationPaymentId?.ifBlank { message.paymentId }
                    ?: message.paymentId
                val livePay = myPartnerPayments.firstOrNull {
                    (resolvedPayId.isNotBlank() && it.id == resolvedPayId) ||
                        (partnerId.isNotBlank() && it.partnerId == partnerId && it.publicationId.isBlank())
                }
                val amount = livePay?.amountCfa?.takeIf { it > 0L }
                    ?: liveReq?.activationFeeCfa?.takeIf { it > 0L }
                    ?: liveSpace?.activationFeeCfa?.takeIf { it > 0L }
                    ?: message.paymentAmountCfa
                val reason = livePay?.rejectionReason?.ifBlank { message.paymentRejectionReason }
                    ?: message.paymentRejectionReason
                val rejectedValue = PartnershipPaymentStatus.REJETE.firestoreValue
                val confirmedValue = PartnershipPaymentStatus.CONFIRME.firestoreValue
                val status = when {
                    liveReq == null && liveSpace == null && livePay == null ->
                        PaymentDossierLiveStatus.REJECTED
                    livePay?.status == rejectedValue || liveSpace?.activationPaymentStatus == rejectedValue ->
                        PaymentDossierLiveStatus.REJECTED
                    liveReq?.status == PartnershipRequestStatus.ACCEPTEE.firestoreValue &&
                        (message.paymentDossierType != PaymentDossierTypes.ACTIVATION_ESPACE ||
                            liveSpace?.spaceEnabled == true) -> PaymentDossierLiveStatus.COMPLETED
                    livePay?.status == confirmedValue || liveSpace?.activationPaymentStatus == confirmedValue ->
                        PaymentDossierLiveStatus.CONFIRMED
                    else -> PaymentDossierLiveStatus.RESUBMITTED
                }
                ResolvedPaymentDossierState(
                    status = status,
                    amountCfa = amount,
                    rejectionReason = reason
                )
            }
        }
    }

    val isRejected = resolved.status == PaymentDossierLiveStatus.REJECTED
    val containerColor = when (resolved.status) {
        PaymentDossierLiveStatus.REJECTED -> colors.refusalRedBg
        PaymentDossierLiveStatus.COMPLETED, PaymentDossierLiveStatus.CONFIRMED -> colors.greenPrimary.copy(alpha = 0.1f)
        PaymentDossierLiveStatus.RESUBMITTED -> colors.brandOrange.copy(alpha = 0.1f)
    }
    val borderColor = when (resolved.status) {
        PaymentDossierLiveStatus.REJECTED -> colors.errorBorder
        PaymentDossierLiveStatus.COMPLETED, PaymentDossierLiveStatus.CONFIRMED -> colors.greenPrimary
        PaymentDossierLiveStatus.RESUBMITTED -> colors.brandOrange
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("assistant_payment_dossier_$msgKey")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = when (resolved.status) {
                        PaymentDossierLiveStatus.REJECTED -> Icons.Rounded.Error
                        PaymentDossierLiveStatus.COMPLETED, PaymentDossierLiveStatus.CONFIRMED -> Icons.Rounded.CheckCircle
                        PaymentDossierLiveStatus.RESUBMITTED -> Icons.Rounded.Schedule
                    },
                    contentDescription = null,
                    tint = when (resolved.status) {
                        PaymentDossierLiveStatus.REJECTED -> colors.errorText
                        PaymentDossierLiveStatus.COMPLETED, PaymentDossierLiveStatus.CONFIRMED -> colors.greenDark
                        PaymentDossierLiveStatus.RESUBMITTED -> colors.brandOrange
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when (resolved.status) {
                        PaymentDossierLiveStatus.REJECTED -> stringResource(R.string.payment_invalid_status_banner)
                        PaymentDossierLiveStatus.RESUBMITTED -> stringResource(R.string.payment_dossier_status_resubmitted)
                        PaymentDossierLiveStatus.CONFIRMED -> stringResource(R.string.payment_dossier_status_confirmed)
                        PaymentDossierLiveStatus.COMPLETED -> stringResource(R.string.payment_dossier_status_completed)
                    },
                    color = when (resolved.status) {
                        PaymentDossierLiveStatus.REJECTED -> colors.errorText
                        PaymentDossierLiveStatus.COMPLETED, PaymentDossierLiveStatus.CONFIRMED -> colors.greenDark
                        PaymentDossierLiveStatus.RESUBMITTED -> colors.brandOrange
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                )
            }

            if (resolved.rejectionReason.isNotBlank()) {
                Text(
                    text = stringResource(R.string.payment_invalid_reason_format, resolved.rejectionReason),
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                )
            }

            if (resolved.amountCfa > 0L) {
                Text(
                    text = stringResource(
                        R.string.payment_invalid_amount_format,
                        formatAmountWithCfa(resolved.amountCfa.toString())
                    ),
                    color = colors.boutiqueNavy,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                )
            }

            if (isRejected) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onEditPaymentDossier,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, colors.boutiqueNavy),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.pureWhite,
                            contentColor = colors.boutiqueNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("assistant_payment_edit_$msgKey")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.payment_invalid_edit_cta),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onRetryPaymentDossier,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brandOrange,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("assistant_payment_retry_$msgKey")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.payment_invalid_retry_cta),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (message.paymentDossierType == PaymentDossierTypes.PUBLICATION_BOOST) {
                AssistantBoostActionSection(
                    message = message,
                    liveBoost = liveBoost,
                    msgKey = msgKey,
                    onTrackBoost = onTrackBoost,
                    onOpenExternalUrl = onOpenExternalUrl
                )
            }
        }
    }
}

@Composable
private fun AssistantBoostActionSection(
    message: AssistantMessage,
    liveBoost: BoostRequestDoc?,
    msgKey: String,
    onTrackBoost: (BoostRequestDoc) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val effectiveStatus = liveBoost?.status?.ifBlank { message.boostStatus } ?: message.boostStatus
    val effectiveUrl = liveBoost?.boostedPublicationUrl?.ifBlank { message.boostedPublicationUrl }
        ?: message.boostedPublicationUrl
    val effectivePlatform = liveBoost?.platform?.ifBlank { message.boostPlatform }
        ?: message.boostPlatform.ifBlank { BoostAdPlatform.FACEBOOK.name }

    val resolvedDoc = liveBoost ?: BoostRequestDoc(
        id = message.boostRequestId,
        boostId = message.boostRequestId,
        userId = message.threadUserId,
        publicationTitle = message.title.ifBlank { "Demande de boostage" },
        platform = effectivePlatform,
        status = effectiveStatus.ifBlank { BoostRequestStatus.EN_ATTENTE_ADMIN },
        boostedPublicationUrl = effectiveUrl
    )

    val (badgeLabel, badgeBg, badgeFg) = when (effectiveStatus) {
        BoostRequestStatus.TERMINE -> Triple(
            stringResource(R.string.assistant_boost_badge_completed),
            colors.greenPrimary.copy(alpha = 0.16f),
            colors.greenDark
        )
        BoostRequestStatus.EN_COURS -> Triple(
            stringResource(R.string.assistant_boost_badge_in_progress),
            colors.brandOrange.copy(alpha = 0.16f),
            colors.brandOrange
        )
        BoostRequestStatus.PAIEMENT_REJETE -> Triple(
            stringResource(R.string.payment_invalid_status_banner),
            colors.refusalRedBg,
            colors.errorText
        )
        else -> Triple(
            stringResource(R.string.admin_boosts_status_pending),
            colors.boutiqueBlue.copy(alpha = 0.14f),
            colors.boutiqueBlue
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            shape = CircleShape,
            color = badgeBg,
            modifier = Modifier.testTag("assistant_boost_badge_$msgKey")
        ) {
            Text(
                text = badgeLabel,
                color = badgeFg,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        OutlinedButton(
            onClick = { onTrackBoost(resolvedDoc) },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, colors.boutiqueNavy),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("assistant_boost_track_$msgKey")
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = colors.boutiqueNavy,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.assistant_boost_track_cta),
                color = colors.boutiqueNavy,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp
            )
        }

        if (isValidMandatoryBoostFinalUrl(effectiveUrl)) {
            Button(
                onClick = { onOpenExternalUrl(effectiveUrl) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.greenPrimary,
                    contentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("assistant_boost_open_url_$msgKey")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.assistant_boost_view_link_cta),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}

@Composable
private fun SwipeableConversationItem(
    conversation: Conversation,
    currentUserId: String,
    onOpen: () -> Unit,
    onHide: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { targetValue ->
            when (targetValue) {
                SwipeToDismissBoxValue.EndToStart -> {
                    onOpen()
                    false
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onHide()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("conversation_swipe_${conversation.id}"),
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isSwipeLeftOpen = direction == SwipeToDismissBoxValue.EndToStart
            val isSwipeRightHide = direction == SwipeToDismissBoxValue.StartToEnd
            val bgColor = when {
                isSwipeLeftOpen -> colors.greenPrimary
                isSwipeRightHide -> colors.boutiqueBlue
                else -> colors.pureWhite.copy(alpha = 0f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
                    .padding(horizontal = 22.dp)
            ) {
                if (isSwipeRightHide) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("conversation_swipe_hide_bg_${conversation.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = stringResource(R.string.messaging_swipe_hide),
                            tint = colors.pureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.messaging_swipe_hide),
                            color = colors.pureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
                if (isSwipeLeftOpen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .testTag("conversation_swipe_open_bg_${conversation.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = stringResource(R.string.messaging_swipe_open),
                            tint = colors.pureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.messaging_swipe_open),
                            color = colors.pureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    ) {
        ConversationCard(
            conversation = conversation,
            currentUserId = currentUserId,
            onClick = onOpen,
            onDeleteClick = onDeleteClick
        )
    }
}

@Composable
private fun ConversationCard(
    conversation: Conversation,
    currentUserId: String,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val otherName = if (conversation.workerUid == currentUserId) {
        conversation.visitorName.ifBlank { conversation.lastSenderName }
    } else {
        conversation.workerName
    }
    val isUnread = conversation.unreadByUid == currentUserId
    val timeFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE) }
    val timeText = remember(conversation.updatedAt, conversation.createdAt) {
        val ts = conversation.updatedAt ?: conversation.createdAt
        if (ts != null) timeFormat.format(ts.toDate()) else ""
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.pureWhite,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("conversation_card_${conversation.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 14.dp, bottom = 14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isUnread) colors.greenPrimary else colors.brandOrange,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = stringResource(R.string.cd_chat_icon),
                        tint = colors.pureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = otherName.ifBlank { "Utilisateur" },
                        color = colors.inkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (timeText.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timeText,
                            color = colors.recapLabel,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = conversation.providerService,
                    color = colors.greenPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = conversation.lastMessageText,
                        color = if (isUnread) colors.inkBlack else colors.cardSubtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.5.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (isUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.greenPrimary
                        ) {
                            Text(
                                text = stringResource(R.string.msg_unread_badge),
                                color = colors.pureWhite,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("conversation_delete_${conversation.id}")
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
}
