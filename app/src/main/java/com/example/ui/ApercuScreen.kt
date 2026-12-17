@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui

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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.Conversation
import com.example.data.ModerationStatus
import com.example.data.PartnerPublicProfile
import com.example.data.PublicationBoostPayload
import com.example.data.PublicationWhatsappSharePayload
import com.example.data.ServiceProvider
import com.example.data.isExpired
import com.example.data.rememberCurrentEpochMs
import com.example.data.toWhatsappSharePayload
import com.example.ui.components.BackPillButton
import com.example.ui.components.DeleteProviderConfirmationDialog
import com.example.ui.components.ExpiredPublicationDeleteConfirmationDialog
import com.example.ui.components.IndependentPhotoPreviewWindow
import com.example.ui.components.PageContainer
import com.example.ui.components.PhotoPreviewRequest
import com.example.ui.components.ProviderDetailSheet
import com.example.ui.components.ProviderPresentationCard
import com.example.ui.components.ProviderSearchBar
import com.example.ui.components.PublicationExpiredOwnerOverlay
import com.example.ui.components.PublicationExpiredPublicOverlay
import com.example.ui.components.UserModerationStatusCard
import com.example.ui.theme.LocalRelationColors

@Composable
fun ApercuScreen(
    currentUserId: String,
    providersState: StreamUiState<List<ServiceProvider>>,
    conversations: List<Conversation>,
    unreadCount: Int,
    isSendingMessage: Boolean,
    onBack: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onToggleOnline: (ServiceProvider) -> Unit,
    onDeleteProvider: (ServiceProvider) -> Unit,
    onSendServiceRequest: (ServiceProvider, String, () -> Unit) -> Unit,
    myProviders: List<ServiceProvider> = emptyList(),
    onResubmitRefusedProvider: (ServiceProvider) -> Unit = {},
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onCallOwner: (String) -> Unit = {},
    onOpenWhatsapp: (String) -> Unit = {},
    onOpenWhatsappWithTitle: ((phone: String, publicationTitle: String) -> Unit)? = null,
    onOpenWhatsappPublication: ((PublicationWhatsappSharePayload) -> Unit)? = null,
    onUpdateProviderDescriptions: ((providerId: String, presentation: String, opportunite: String, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onBoostFeedback: (String) -> Unit = {},
    onOpenBoostForm: ((PublicationBoostPayload, BoostAdPlatform) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf<ServiceProvider?>(null) }
    var editedProviderDescriptions by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }
    var openRequestComposerOnSheet by remember { mutableStateOf(false) }
    var providerPendingDelete by remember { mutableStateOf<ServiceProvider?>(null) }
    var activePhotoPreview by remember { mutableStateOf<PhotoPreviewRequest?>(null) }
    val nowMs = rememberCurrentEpochMs()

    PageContainer {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactHeader = maxWidth < 370.dp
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BackPillButton(onClick = onBack, compact = isCompactHeader)

                    Spacer(modifier = Modifier.width(8.dp))

                    InboxPillButton(
                        unreadCount = unreadCount,
                        onClick = onOpenInbox,
                        compact = isCompactHeader,
                        modifier = Modifier.testTag("apercu_inbox_button")
                    )
                }

            Spacer(modifier = Modifier.height(16.dp))

            val heading = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.pureBlack)) {
                    append(stringResource(R.string.apercu_title_black))
                }
                withStyle(SpanStyle(color = colors.pureWhite)) {
                    append(stringResource(R.string.apercu_title_white))
                }
            }
            Text(
                text = heading,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            ProviderSearchBar(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                testTag = "apercu_search_input"
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (providersState) {
                is StreamUiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        CircularProgressIndicator(color = colors.pureWhite)
                    }
                }
                is StreamUiState.Error -> {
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
                                text = providersState.message,
                                color = colors.errorText,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                }
                is StreamUiState.Success -> {
                    val cleanQuery = searchQuery.trim().lowercase()
                    val filtered = remember(providersState.data, cleanQuery, editedProviderDescriptions) {
                        val displayProviders = providersState.data.map { p ->
                            val localEdit = editedProviderDescriptions[p.id]
                            if (localEdit != null && (p.presentation != localEdit.first || p.opportunite != localEdit.second)) {
                                p.copy(presentation = localEdit.first, opportunite = localEdit.second)
                            } else {
                                p
                            }
                        }
                        if (cleanQuery.isEmpty()) {
                            displayProviders
                        } else {
                            displayProviders.filter { p ->
                                p.nom.lowercase().contains(cleanQuery) ||
                                    p.metier.lowercase().contains(cleanQuery) ||
                                    p.domaine.lowercase().contains(cleanQuery) ||
                                    p.ville.lowercase().contains(cleanQuery) ||
                                    p.zone.lowercase().contains(cleanQuery)
                            }
                        }
                    }

                    val nonPublicMine = remember(myProviders) {
                        myProviders.filter { it.visibility != "public" }
                    }
                    val expiredMine = remember(myProviders, nowMs) {
                        myProviders.filter { it.isExpired(nowMs) }
                    }

                    if (filtered.isEmpty() && nonPublicMine.isEmpty() && expiredMine.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.pureWhite,
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (providersState.data.isEmpty()) {
                                        stringResource(R.string.apercu_empty)
                                    } else {
                                        stringResource(R.string.apercu_empty_search)
                                    },
                                    color = colors.cardSubtitle,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier.padding(28.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(bottom = 14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (nonPublicMine.isNotEmpty() || expiredMine.isNotEmpty()) {
                                item(key = "apercu_my_moderation_header") {
                                    Text(
                                        text = stringResource(R.string.apercu_my_publications_section),
                                        color = colors.pureWhite,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp
                                        ),
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .testTag("apercu_my_moderation_header")
                                    )
                                }
                                items(nonPublicMine, key = { "mine_${it.id}" }) { provider ->
                                    val modStatus = ModerationStatus.fromFirestore(
                                        provider.moderationStatus,
                                        provider.visibility
                                    )
                                    UserModerationStatusCard(
                                        title = listOf(
                                            provider.nom,
                                            provider.metier.ifBlank { provider.domaine }
                                        ).filter { it.isNotBlank() }.joinToString(" · "),
                                        subtitle = listOf(provider.ville, provider.zone)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        moderationStatus = modStatus,
                                        rejectionReason = provider.rejectionReason,
                                        rejectionMessage = provider.rejectionMessage,
                                        onRetryClick = { onResubmitRefusedProvider(provider) },
                                        onDeleteClick = { providerPendingDelete = provider },
                                        testTagPrefix = "my_provider_mod_${provider.id}"
                                    )
                                }
                                items(expiredMine, key = { "expired_mine_${it.id}" }) { provider ->
                                    PublicationExpiredOwnerOverlay(
                                        onReactivate = { onResubmitRefusedProvider(provider) },
                                        onRetire = { providerPendingDelete = provider },
                                        cornerShape = RoundedCornerShape(20.dp),
                                        tagSuffix = "apercu_mine_${provider.id}"
                                    ) {
                                        ProviderPresentationCard(
                                            provider = provider,
                                            isMine = true,
                                            onOpenPhotoPreview = { _, _ -> },
                                            onRequestDelete = {},
                                            onShowDetails = {},
                                            onChatClick = {},
                                            onToggleOnline = {},
                                            publicPartners = publicPartners,
                                            onOpenPartner = {},
                                            onWhatsappClick = {},
                                            onCallClick = {}
                                        )
                                    }
                                }
                            }
                            if (filtered.isEmpty()) {
                                item(key = "apercu_empty_public_card") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = colors.pureWhite,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (providersState.data.isEmpty()) {
                                                stringResource(R.string.apercu_empty)
                                            } else {
                                                stringResource(R.string.apercu_empty_search)
                                            },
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
                                items(filtered, key = { it.id }) { provider ->
                                    val isMine = provider.ownerUid == currentUserId
                                    val isProviderExpired = provider.isExpired(nowMs)
                                    val existingConv = remember(conversations, provider.ownerUid, currentUserId) {
                                        conversations.firstOrNull { conv ->
                                            provider.ownerUid in conv.participantUids &&
                                                currentUserId in conv.participantUids
                                        }
                                    }
                                    if (isProviderExpired) {
                                        PublicationExpiredPublicOverlay(
                                            cornerShape = RoundedCornerShape(20.dp),
                                            tagSuffix = "apercu_pub_${provider.id}"
                                        ) {
                                            ProviderPresentationCard(
                                                provider = provider,
                                                isMine = isMine,
                                                onOpenPhotoPreview = { _, _ -> },
                                                onRequestDelete = {},
                                                onShowDetails = {},
                                                onChatClick = {},
                                                onToggleOnline = {},
                                                publicPartners = publicPartners,
                                                onOpenPartner = {},
                                                onWhatsappClick = {},
                                                onCallClick = {}
                                            )
                                        }
                                    } else {
                                        ProviderPresentationCard(
                                            provider = provider,
                                            isMine = isMine,
                                            onOpenPhotoPreview = { pageIdx, anchorBottomOnScreenPx ->
                                                if (provider.photoDataList.isNotEmpty()) {
                                                    activePhotoPreview = PhotoPreviewRequest(
                                                        itemId = provider.id,
                                                        title = provider.nom,
                                                        photos = provider.photoDataList,
                                                        initialPage = pageIdx,
                                                        anchorBottomOnScreenPx = anchorBottomOnScreenPx
                                                    )
                                                }
                                            },
                                            onRequestDelete = {
                                                if (isMine) {
                                                    providerPendingDelete = provider
                                                }
                                            },
                                            onShowDetails = {
                                                openRequestComposerOnSheet = false
                                                selectedProvider = provider
                                            },
                                            onChatClick = {
                                                if (isMine) {
                                                    onOpenInbox()
                                                } else if (existingConv != null) {
                                                    onOpenConversation(existingConv.id)
                                                } else {
                                                    openRequestComposerOnSheet = true
                                                    selectedProvider = provider
                                                }
                                            },
                                            onToggleOnline = { onToggleOnline(provider) },
                                            publicPartners = publicPartners,
                                            onOpenPartner = onOpenPartner,
                                            onWhatsappClick = {
                                                if (onOpenWhatsappPublication != null) {
                                                    onOpenWhatsappPublication(provider.toWhatsappSharePayload())
                                                } else {
                                                    val targetPhone = provider.resolvedWhatsappPhone()
                                                    val pubTitle = provider.metier
                                                        .ifBlank { provider.domaine }
                                                        .ifBlank { provider.nom }
                                                    if (onOpenWhatsappWithTitle != null) {
                                                        onOpenWhatsappWithTitle(targetPhone, pubTitle)
                                                    } else {
                                                        onOpenWhatsapp(targetPhone)
                                                    }
                                                }
                                            },
                                            onCallClick = {
                                                onCallOwner(provider.resolvedWhatsappPhone())
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.apercu_subtitle),
                color = colors.pureWhite,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 14.dp)
                    .testTag("apercu_bottom_subtitle")
            )
        }
        }
    }

    val pendingDeleteTarget = providerPendingDelete
    if (pendingDeleteTarget != null) {
        if (pendingDeleteTarget.isExpired(nowMs)) {
            ExpiredPublicationDeleteConfirmationDialog(
                onConfirmDelete = {
                    providerPendingDelete = null
                    if (selectedProvider?.id == pendingDeleteTarget.id) {
                        selectedProvider = null
                    }
                    if (activePhotoPreview?.itemId == pendingDeleteTarget.id) {
                        activePhotoPreview = null
                    }
                    onDeleteProvider(pendingDeleteTarget)
                },
                onDismiss = { providerPendingDelete = null }
            )
        } else {
            DeleteProviderConfirmationDialog(
                onConfirm = {
                    providerPendingDelete = null
                    if (selectedProvider?.id == pendingDeleteTarget.id) {
                        selectedProvider = null
                    }
                    if (activePhotoPreview?.itemId == pendingDeleteTarget.id) {
                        activePhotoPreview = null
                    }
                    onDeleteProvider(pendingDeleteTarget)
                },
                onDismiss = { providerPendingDelete = null }
            )
        }
    }

    val currentDetail = selectedProvider?.let { sel ->
        val live = (providersState as? StreamUiState.Success)?.data?.firstOrNull { it.id == sel.id }
            ?: myProviders.firstOrNull { it.id == sel.id }
            ?: sel
        val localEdit = editedProviderDescriptions[live.id]
        if (localEdit != null && (live.presentation != localEdit.first || live.opportunite != localEdit.second)) {
            live.copy(presentation = localEdit.first, opportunite = localEdit.second)
        } else {
            live
        }
    }
    if (currentDetail != null && !currentDetail.isExpired(nowMs)) {
        val existingConv = conversations.firstOrNull { conv ->
            currentDetail.ownerUid in conv.participantUids &&
                currentUserId in conv.participantUids
        }
        ProviderDetailSheet(
            provider = currentDetail,
            isMine = currentDetail.ownerUid == currentUserId,
            existingConversation = existingConv,
            initialExpandComposer = openRequestComposerOnSheet,
            isSendingMessage = isSendingMessage,
            onDismiss = { selectedProvider = null },
            onToggleOnline = { onToggleOnline(currentDetail) },
            onOpenExistingChat = { convId ->
                selectedProvider = null
                onOpenConversation(convId)
            },
            onSendServiceRequest = { text ->
                onSendServiceRequest(currentDetail, text) {
                    selectedProvider = null
                }
            },
            onOpenPhotoPreview = { pageIdx, anchorBottomOnScreenPx ->
                if (currentDetail.photoDataList.isNotEmpty()) {
                    activePhotoPreview = PhotoPreviewRequest(
                        itemId = currentDetail.id,
                        title = currentDetail.nom,
                        photos = currentDetail.photoDataList,
                        initialPage = pageIdx,
                        anchorBottomOnScreenPx = anchorBottomOnScreenPx
                    )
                }
            },
            publicPartners = publicPartners,
            onOpenPartner = onOpenPartner,
            onOpenExternalUrl = onOpenExternalUrl,
            onCallOwner = {
                onCallOwner(currentDetail.resolvedWhatsappPhone())
            },
            onOpenWhatsapp = {
                if (onOpenWhatsappPublication != null) {
                    onOpenWhatsappPublication(currentDetail.toWhatsappSharePayload())
                } else {
                    val targetPhone = currentDetail.resolvedWhatsappPhone()
                    val pubTitle = currentDetail.metier
                        .ifBlank { currentDetail.domaine }
                        .ifBlank { currentDetail.nom }
                    if (onOpenWhatsappWithTitle != null) {
                        onOpenWhatsappWithTitle(targetPhone, pubTitle)
                    } else {
                        onOpenWhatsapp(targetPhone)
                    }
                }
            },
            onUpdateDescriptions = onUpdateProviderDescriptions?.let { updater ->
                { newPres, newOpp, onDone ->
                    updater(currentDetail.id, newPres, newOpp) { ok ->
                        if (ok) {
                            val cleanPres = newPres.trim()
                            val cleanOpp = newOpp.trim()
                            editedProviderDescriptions = editedProviderDescriptions +
                                (currentDetail.id to (cleanPres to cleanOpp))
                            selectedProvider = currentDetail.copy(
                                presentation = cleanPres,
                                opportunite = cleanOpp
                            )
                        }
                        onDone(ok)
                    }
                }
            },
            onBoostFeedback = onBoostFeedback,
            onOpenBoostForm = onOpenBoostForm
        )
    }

    val currentPreview = activePhotoPreview
    if (currentPreview != null && currentPreview.photos.isNotEmpty()) {
        IndependentPhotoPreviewWindow(
            request = currentPreview,
            onDismiss = { activePhotoPreview = null }
        )
    }
}

@Composable
fun InboxPillButton(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    showBubbleDots: Boolean = false,
    compact: Boolean = false
) {
    val colors = LocalRelationColors.current
    val resolvedTint = iconTint ?: colors.greenPrimary
    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.pureWhite,
            shadowElevation = 3.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    horizontal = if (compact) 9.dp else 11.dp,
                    vertical = 6.dp
                )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(if (compact) 16.dp else 17.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = stringResource(R.string.cd_chat_icon),
                        tint = resolvedTint,
                        modifier = Modifier.size(if (compact) 15.dp else 16.dp)
                    )
                    if (showBubbleDots) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(2.dp)
                                        .clip(CircleShape)
                                        .background(colors.pureWhite)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(if (compact) 4.dp else 5.dp))
                Text(
                    text = stringResource(R.string.msg_inbox_button),
                    color = colors.inkBlack,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 12.sp else 13.sp
                    )
                )
                if (unreadCount > 0) {
                    Spacer(modifier = Modifier.width(if (compact) 4.dp else 5.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                            .background(colors.greenPrimary, CircleShape)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = unreadCount.toString(),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }
        }
    }
}
