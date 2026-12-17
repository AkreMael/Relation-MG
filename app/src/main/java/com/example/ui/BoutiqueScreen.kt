@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.example.ui.components.FrenchCorrectionSuggestionBar
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.Conversation
import com.example.data.ImageCompressionHelper
import com.example.data.ImmobilierTransactionMode
import com.example.data.ModerationStatus
import com.example.data.PartnerPublicProfile
import com.example.data.PublicationBoostPayload
import com.example.data.PublicationWhatsappSharePayload
import com.example.data.formatAmountWithCfa
import com.example.data.isExpired
import com.example.data.rememberCurrentEpochMs
import com.example.data.toBoostPayload
import com.example.data.toWhatsappSharePayload
import com.example.ui.components.AutoScrollPublicationPagerEffect
import com.example.ui.components.AssociatedPartnerRow
import com.example.ui.components.BackPillButton
import com.example.ui.components.BoostPublicationDialog
import com.example.ui.components.BoutiqueCategoryPickerDialog
import com.example.ui.components.DiscreetTopBoostButton
import com.example.ui.components.EditDescriptionSmallIconButton
import com.example.ui.components.EditPublicationDescriptionDialog
import com.example.ui.components.EditableDescriptionField
import com.example.ui.components.ExpiredPublicationDeleteConfirmationDialog
import com.example.ui.components.IndependentPhotoPreviewWindow
import com.example.ui.components.PhotoPreviewRequest
import com.example.ui.components.PublicationContactIconsRow
import com.example.ui.components.PublicationDetailHeaderBlock
import com.example.ui.components.PublicationDetailIconRow
import com.example.ui.components.PublicationDetailIconSection
import com.example.ui.components.PublicationDetailPhotoCarousel
import com.example.ui.components.PublicationExpiredOwnerOverlay
import com.example.ui.components.PublicationExpiredPublicOverlay
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.components.UserModerationStatusCard
import com.example.ui.components.publicationCarouselSlideIndex
import com.example.ui.components.rememberPublicationCarouselPagerState
import com.example.ui.theme.LocalRelationColors
import kotlin.math.roundToInt

@Composable
fun BoutiqueScreen(
    currentUserId: String,
    selectedSelectorCategory: BoutiqueCategory?,
    listingsState: StreamUiState<List<BoutiqueListing>>,
    conversations: List<Conversation>,
    unreadCount: Int,
    isSendingMessage: Boolean,
    onBack: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onSelectorCategoryChange: (BoutiqueCategory) -> Unit,
    onProceedToForm: () -> Unit,
    onDeleteListing: (BoutiqueListing) -> Unit,
    onSendMessageToOwner: (BoutiqueListing, String, () -> Unit) -> Unit,
    onCallOwner: (String) -> Unit,
    onOpenWhatsapp: (String) -> Unit,
    myListings: List<BoutiqueListing> = emptyList(),
    onResubmitRefusedListing: (BoutiqueListing) -> Unit = {},
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onOpenWhatsappWithTitle: ((phone: String, publicationTitle: String) -> Unit)? = null,
    onOpenWhatsappPublication: ((PublicationWhatsappSharePayload) -> Unit)? = null,
    onUpdateListingDescriptions: ((listingId: String, category: String, description: String, servicesInfo: String?, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onBoostFeedback: (String) -> Unit = {},
    onOpenBoostForm: ((PublicationBoostPayload, BoostAdPlatform) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    var selectedFilterCategory by rememberSaveable { mutableStateOf<BoutiqueCategory?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var isCategoryPickerVisible by remember { mutableStateOf(false) }
    var listingPendingDelete by remember { mutableStateOf<BoutiqueListing?>(null) }
    var selectedListingForDetail by remember { mutableStateOf<BoutiqueListing?>(null) }
    var editedBoutiqueDescriptions by remember { mutableStateOf<Map<String, Pair<String, String?>>>(emptyMap()) }
    var openComposerOnDetail by remember { mutableStateOf(false) }
    var activePhotoPreview by remember { mutableStateOf<PhotoPreviewRequest?>(null) }
    val nowMs = rememberCurrentEpochMs()

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            colors.boutiqueBgTop,
            colors.boutiqueBgMid,
            colors.boutiqueBgBottom
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGradient)
    ) {
        val isCompactHeader = maxWidth < 370.dp
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 14.dp)
                    .padding(top = 12.dp)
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
                        modifier = Modifier.testTag("boutique_inbox_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val filteredListings = remember(listingsState, selectedFilterCategory, searchQuery, editedBoutiqueDescriptions) {
                    val raw = (listingsState as? StreamUiState.Success)?.data.orEmpty().map { item ->
                        val localEdit = editedBoutiqueDescriptions[item.id]
                        if (localEdit != null &&
                            (item.description != localEdit.first || (localEdit.second != null && item.servicesInfo != localEdit.second))
                        ) {
                            item.copy(
                                description = localEdit.first,
                                servicesInfo = localEdit.second ?: item.servicesInfo
                            )
                        } else {
                            item
                        }
                    }
                    val q = searchQuery.trim().lowercase()
                    raw.filter { item ->
                        val catMatches = selectedFilterCategory == null ||
                            BoutiqueCategory.fromFirestore(item.category) == selectedFilterCategory
                        val queryMatches = q.isEmpty() ||
                            item.title.lowercase().contains(q) ||
                            item.description.lowercase().contains(q) ||
                            item.location.lowercase().contains(q) ||
                            item.propertyType.lowercase().contains(q) ||
                            item.servicesInfo.lowercase().contains(q)
                        catMatches && queryMatches
                    }
                }

                val nonPublicMine = remember(myListings) {
                    myListings.filter { it.visibility != "public" }
                }
                val expiredMine = remember(myListings, nowMs) {
                    myListings.filter { it.isExpired(nowMs) }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("boutique_grid")
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.boutique_selector_label),
                                color = colors.pureWhite,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp
                                ),
                                modifier = Modifier.testTag("boutique_selector_label")
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { isCategoryPickerVisible = true }
                                        .testTag("boutique_choose_publication_button")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.pureWhite,
                                        border = BorderStroke(
                                            1.dp,
                                            colors.brandOrange.copy(alpha = 0.28f)
                                        ),
                                        shadowElevation = 3.dp
                                    ) {
                                        Text(
                                            text = stringResource(R.string.boutique_choose_publication_cta),
                                            color = colors.brandOrange,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = if (isCompactHeader) 11.sp else 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.2.sp
                                            ),
                                            modifier = Modifier.padding(
                                                horizontal = if (isCompactHeader) 12.dp else 14.dp,
                                                vertical = 8.dp
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                IconButton(
                                    onClick = {
                                        isSearchExpanded = !isSearchExpanded
                                        if (!isSearchExpanded) {
                                            searchQuery = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("boutique_search_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.cd_search),
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isSearchExpanded || searchQuery.isNotEmpty()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.pureWhite.copy(alpha = 0.96f),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = stringResource(R.string.cd_search),
                                                tint = colors.inkBlack,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Box(modifier = Modifier.weight(1f)) {
                                                if (searchQuery.isEmpty()) {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.boutique_search_placeholder
                                                        ),
                                                        color = colors.recapLabel,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                                BasicTextField(
                                                    value = searchQuery,
                                                    onValueChange = { searchQuery = it },
                                                    singleLine = true,
                                                    cursorBrush = SolidColor(colors.inkBlack),
                                                    textStyle = TextStyle(
                                                        color = colors.inkBlack,
                                                        fontSize = 15.sp,
                                                        fontFamily = MaterialTheme.typography.bodyMedium.fontFamily
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("boutique_search_input")
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    searchQuery = ""
                                                    isSearchExpanded = false
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = stringResource(
                                                        R.string.apercu_detail_close
                                                    ),
                                                    tint = colors.inkBlack,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_all),
                                    selected = selectedFilterCategory == null,
                                    onClick = { selectedFilterCategory = null },
                                    testTag = "boutique_filter_all"
                                )
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_affiches),
                                    selected = selectedFilterCategory == BoutiqueCategory.AFFICHES,
                                    onClick = { selectedFilterCategory = BoutiqueCategory.AFFICHES },
                                    testTag = "boutique_filter_affiches"
                                )
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_location),
                                    selected = selectedFilterCategory == BoutiqueCategory.LOCATION,
                                    onClick = { selectedFilterCategory = BoutiqueCategory.LOCATION },
                                    testTag = "boutique_filter_location"
                                )
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_vente),
                                    selected = selectedFilterCategory == BoutiqueCategory.VENTE,
                                    onClick = { selectedFilterCategory = BoutiqueCategory.VENTE },
                                    testTag = "boutique_filter_vente"
                                )
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_immobilier),
                                    selected = selectedFilterCategory == BoutiqueCategory.IMMOBILIER,
                                    onClick = { selectedFilterCategory = BoutiqueCategory.IMMOBILIER },
                                    testTag = "boutique_filter_immobilier"
                                )
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_residence),
                                    selected = selectedFilterCategory == BoutiqueCategory.RESIDENCE,
                                    onClick = { selectedFilterCategory = BoutiqueCategory.RESIDENCE },
                                    testTag = "boutique_filter_residence"
                                )
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_hotel),
                                    selected = selectedFilterCategory == BoutiqueCategory.HOTEL,
                                    onClick = { selectedFilterCategory = BoutiqueCategory.HOTEL },
                                    testTag = "boutique_filter_hotel"
                                )
                                BoutiqueFilterChip(
                                    label = stringResource(R.string.boutique_filter_restaurant),
                                    selected = selectedFilterCategory == BoutiqueCategory.RESTAURANT,
                                    onClick = { selectedFilterCategory = BoutiqueCategory.RESTAURANT },
                                    testTag = "boutique_filter_restaurant"
                                )
                            }
                        }
                    }

                    if (nonPublicMine.isNotEmpty() || expiredMine.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("boutique_my_moderation_section")
                            ) {
                                Text(
                                    text = stringResource(R.string.boutique_my_publications_section),
                                    color = colors.pureWhite,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp
                                    ),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                nonPublicMine.forEach { listing ->
                                    val modStatus = ModerationStatus.fromFirestore(
                                        listing.moderationStatus,
                                        listing.visibility
                                    )
                                    UserModerationStatusCard(
                                        title = listing.title.ifBlank { boutiqueBadgeLabel(listing) },
                                        subtitle = listOf(
                                            boutiqueBadgeLabel(listing),
                                            formatAmountWithCfa(listing.priceText),
                                            listing.location
                                        ).filter { it.isNotBlank() }.joinToString(" · "),
                                        moderationStatus = modStatus,
                                        rejectionReason = listing.rejectionReason,
                                        rejectionMessage = listing.rejectionMessage,
                                        onRetryClick = { onResubmitRefusedListing(listing) },
                                        onDeleteClick = { listingPendingDelete = listing },
                                        testTagPrefix = "my_boutique_mod_${listing.id}"
                                    )
                                }
                            }
                        }
                        if (expiredMine.isNotEmpty()) {
                            items(expiredMine, key = { "expired_mine_${it.id}" }) { listing ->
                                PublicationExpiredOwnerOverlay(
                                    onReactivate = { onResubmitRefusedListing(listing) },
                                    onRetire = { listingPendingDelete = listing },
                                    cornerShape = RoundedCornerShape(18.dp),
                                    tagSuffix = "boutique_mine_${listing.id}"
                                ) {
                                    BoutiqueGridCard(
                                        listing = listing,
                                        isMine = true,
                                        onOpenPhotoPreview = { _, _ -> },
                                        onRequestDelete = {},
                                        onCardDetailsClick = {},
                                        onMessageClick = {},
                                        onWhatsappClick = {},
                                        onCallClick = {},
                                        publicPartners = publicPartners,
                                        onOpenPartner = {}
                                    )
                                }
                            }
                        }
                    }

                    when (listingsState) {
                        is StreamUiState.Loading -> {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp)
                                ) {
                                    CircularProgressIndicator(color = colors.pureWhite)
                                }
                            }
                        }
                        is StreamUiState.Error -> {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.pureWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = listingsState.message,
                                        color = colors.errorText,
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            }
                        }
                        is StreamUiState.Success -> {
                            if (filteredListings.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = colors.pureWhite,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (listingsState.data.isEmpty()) {
                                                stringResource(R.string.boutique_empty)
                                            } else {
                                                stringResource(R.string.boutique_empty_category)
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
                                items(filteredListings, key = { it.id }) { listing ->
                                    val isMine = listing.ownerUid == currentUserId
                                    val isListingExpired = listing.isExpired(nowMs)
                                    val existingConv = remember(conversations, listing.ownerUid, currentUserId) {
                                        conversations.firstOrNull { conv ->
                                            listing.ownerUid in conv.participantUids &&
                                                currentUserId in conv.participantUids
                                        }
                                    }
                                    if (isListingExpired) {
                                        PublicationExpiredPublicOverlay(
                                            cornerShape = RoundedCornerShape(18.dp),
                                            tagSuffix = "boutique_pub_${listing.id}"
                                        ) {
                                            BoutiqueGridCard(
                                                listing = listing,
                                                isMine = isMine,
                                                onOpenPhotoPreview = { _, _ -> },
                                                onRequestDelete = {},
                                                onCardDetailsClick = {},
                                                onMessageClick = {},
                                                onWhatsappClick = {},
                                                onCallClick = {},
                                                publicPartners = publicPartners,
                                                onOpenPartner = {}
                                            )
                                        }
                                    } else {
                                        BoutiqueGridCard(
                                            listing = listing,
                                            isMine = isMine,
                                            onOpenPhotoPreview = { pageIdx, anchorBottomOnScreenPx ->
                                                if (listing.photoDataList.isNotEmpty()) {
                                                    activePhotoPreview = PhotoPreviewRequest(
                                                        itemId = listing.id,
                                                        title = listing.title,
                                                        photos = listing.photoDataList,
                                                        initialPage = pageIdx,
                                                        anchorBottomOnScreenPx = anchorBottomOnScreenPx
                                                    )
                                                }
                                            },
                                            onRequestDelete = {
                                                if (isMine) listingPendingDelete = listing
                                            },
                                            onCardDetailsClick = {
                                                openComposerOnDetail = false
                                                selectedListingForDetail = listing
                                            },
                                            onMessageClick = {
                                                if (isMine) {
                                                    onOpenInbox()
                                                } else if (existingConv != null) {
                                                    onOpenConversation(existingConv.id)
                                                } else {
                                                    openComposerOnDetail = true
                                                    selectedListingForDetail = listing
                                                }
                                            },
                                            onWhatsappClick = {
                                                if (onOpenWhatsappPublication != null) {
                                                    onOpenWhatsappPublication(
                                                        listing.toWhatsappSharePayload(
                                                            categoryLabel = when (BoutiqueCategory.fromFirestore(listing.category)) {
                                                                BoutiqueCategory.AFFICHES -> "Affiche publicitaire"
                                                                BoutiqueCategory.LOCATION -> "Location"
                                                                BoutiqueCategory.VENTE -> "Vente"
                                                                BoutiqueCategory.IMMOBILIER -> {
                                                                    if (ImmobilierTransactionMode.fromFirestore(listing.transactionType) == ImmobilierTransactionMode.A_VENDRE) {
                                                                        "Immobilier à vendre"
                                                                    } else {
                                                                        "Immobilier à louer"
                                                                    }
                                                                }
                                                                BoutiqueCategory.RESIDENCE -> "Résidence meublée"
                                                                BoutiqueCategory.HOTEL -> "Hôtel"
                                                                BoutiqueCategory.RESTAURANT -> "Restaurant"
                                                            }
                                                        )
                                                    )
                                                } else if (onOpenWhatsappWithTitle != null) {
                                                    val pubTitle = listing.title
                                                        .ifBlank { listing.propertyType }
                                                        .ifBlank { listing.category }
                                                    onOpenWhatsappWithTitle(listing.contactPhone, pubTitle)
                                                } else {
                                                    onOpenWhatsapp(listing.contactPhone)
                                                }
                                            },
                                            onCallClick = {
                                                onCallOwner(listing.contactPhone)
                                            },
                                            publicPartners = publicPartners,
                                            onOpenPartner = onOpenPartner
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

    val pendingDelete = listingPendingDelete
    if (pendingDelete != null) {
        if (pendingDelete.isExpired(nowMs)) {
            ExpiredPublicationDeleteConfirmationDialog(
                onConfirmDelete = {
                    listingPendingDelete = null
                    if (selectedListingForDetail?.id == pendingDelete.id) {
                        selectedListingForDetail = null
                    }
                    if (activePhotoPreview?.itemId == pendingDelete.id) {
                        activePhotoPreview = null
                    }
                    onDeleteListing(pendingDelete)
                },
                onDismiss = { listingPendingDelete = null }
            )
        } else {
            AlertDialog(
                onDismissRequest = { listingPendingDelete = null },
                containerColor = colors.pureWhite,
                titleContentColor = colors.inkBlack,
                textContentColor = colors.inkBlack,
                title = {
                    Text(
                        text = stringResource(R.string.boutique_delete_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.boutique_delete_message),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            listingPendingDelete = null
                            if (selectedListingForDetail?.id == pendingDelete.id) {
                                selectedListingForDetail = null
                            }
                            if (activePhotoPreview?.itemId == pendingDelete.id) {
                                activePhotoPreview = null
                            }
                            onDeleteListing(pendingDelete)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.errorBorder,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("confirm_delete_boutique_button")
                    ) {
                        Text(
                            text = stringResource(R.string.apercu_delete_confirm),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { listingPendingDelete = null },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.apercu_delete_cancel),
                            color = colors.inkBlack,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }
    }

    val detailTarget = selectedListingForDetail?.let { sel ->
        val live = (listingsState as? StreamUiState.Success)?.data?.firstOrNull { it.id == sel.id }
            ?: myListings.firstOrNull { it.id == sel.id }
            ?: sel
        val localEdit = editedBoutiqueDescriptions[live.id]
        if (localEdit != null &&
            (live.description != localEdit.first || (localEdit.second != null && live.servicesInfo != localEdit.second))
        ) {
            live.copy(
                description = localEdit.first,
                servicesInfo = localEdit.second ?: live.servicesInfo
            )
        } else {
            live
        }
    }
    if (detailTarget != null && !detailTarget.isExpired(nowMs)) {
        val existingConv = conversations.firstOrNull { conv ->
            detailTarget.ownerUid in conv.participantUids &&
                currentUserId in conv.participantUids
        }
        BoutiqueListingDetailSheet(
            listing = detailTarget,
            isMine = detailTarget.ownerUid == currentUserId,
            existingConversation = existingConv,
            initialExpandComposer = openComposerOnDetail,
            isSendingMessage = isSendingMessage,
            onDismiss = { selectedListingForDetail = null },
            onOpenExistingChat = { convId ->
                selectedListingForDetail = null
                onOpenConversation(convId)
            },
            onSendMessage = { text ->
                onSendMessageToOwner(detailTarget, text) {
                    selectedListingForDetail = null
                }
            },
            onCallOwner = { onCallOwner(detailTarget.contactPhone) },
            onOpenWhatsapp = {
                if (onOpenWhatsappPublication != null) {
                    onOpenWhatsappPublication(
                        detailTarget.toWhatsappSharePayload(
                            categoryLabel = when (BoutiqueCategory.fromFirestore(detailTarget.category)) {
                                BoutiqueCategory.AFFICHES -> "Affiche publicitaire"
                                BoutiqueCategory.LOCATION -> "Location"
                                BoutiqueCategory.VENTE -> "Vente"
                                BoutiqueCategory.IMMOBILIER -> {
                                    if (ImmobilierTransactionMode.fromFirestore(detailTarget.transactionType) == ImmobilierTransactionMode.A_VENDRE) {
                                        "Immobilier à vendre"
                                    } else {
                                        "Immobilier à louer"
                                    }
                                }
                                BoutiqueCategory.RESIDENCE -> "Résidence meublée"
                                BoutiqueCategory.HOTEL -> "Hôtel"
                                BoutiqueCategory.RESTAURANT -> "Restaurant"
                            }
                        )
                    )
                } else if (onOpenWhatsappWithTitle != null) {
                    val pubTitle = detailTarget.title
                        .ifBlank { detailTarget.propertyType }
                        .ifBlank { detailTarget.category }
                    onOpenWhatsappWithTitle(detailTarget.contactPhone, pubTitle)
                } else {
                    onOpenWhatsapp(detailTarget.contactPhone)
                }
            },
            onOpenPhotoPreview = { pageIdx, anchorBottomOnScreenPx ->
                if (detailTarget.photoDataList.isNotEmpty()) {
                    activePhotoPreview = PhotoPreviewRequest(
                        itemId = detailTarget.id,
                        title = detailTarget.title,
                        photos = detailTarget.photoDataList,
                        initialPage = pageIdx,
                        anchorBottomOnScreenPx = anchorBottomOnScreenPx
                    )
                }
            },
            publicPartners = publicPartners,
            onOpenPartner = onOpenPartner,
            onOpenExternalUrl = onOpenExternalUrl,
            onUpdateDescriptions = onUpdateListingDescriptions?.let { updater ->
                { newDesc, newServices, onDone ->
                    updater(detailTarget.id, detailTarget.category, newDesc, newServices) { ok ->
                        if (ok) {
                            val cleanDesc = newDesc.trim()
                            val cleanServices = newServices?.trim()
                            editedBoutiqueDescriptions = editedBoutiqueDescriptions +
                                (detailTarget.id to (cleanDesc to cleanServices))
                            selectedListingForDetail = detailTarget.copy(
                                description = cleanDesc,
                                servicesInfo = cleanServices ?: detailTarget.servicesInfo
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

    if (isCategoryPickerVisible) {
        BoutiqueCategoryPickerDialog(
            onSelectCategory = { category ->
                isCategoryPickerVisible = false
                onSelectorCategoryChange(category)
                onProceedToForm()
            },
            onDismiss = { isCategoryPickerVisible = false }
        )
    }
}

@Composable
private fun BoutiqueFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalRelationColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 13.5.sp
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.pureWhite,
            selectedLabelColor = colors.boutiqueBlue,
            containerColor = colors.pureWhite.copy(alpha = 0.16f),
            labelColor = colors.pureWhite
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.pureWhite.copy(alpha = 0.35f),
            selectedBorderColor = colors.pureWhite
        ),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag(testTag)
    )
}

@Composable
private fun BoutiqueGridCard(
    listing: BoutiqueListing,
    isMine: Boolean,
    onOpenPhotoPreview: (Int, Int) -> Unit,
    onRequestDelete: () -> Unit,
    onCardDetailsClick: () -> Unit,
    onMessageClick: () -> Unit,
    onWhatsappClick: () -> Unit,
    onCallClick: () -> Unit,
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val photos = listing.photoDataList
    val hostView = LocalView.current
    var cardBottomOnScreenPx by remember { mutableIntStateOf(0) }
    val categoryBadge = boutiqueBadgeLabel(listing)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.pureWhite,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val scr = IntArray(2)
                val win = IntArray(2)
                hostView.getLocationOnScreen(scr)
                hostView.getLocationInWindow(win)
                val windowOriginOnScreenY = scr[1] - win[1]
                cardBottomOnScreenPx = coords.boundsInWindow().bottom.roundToInt() + windowOriginOnScreenY
            }
            .testTag("boutique_card_${listing.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(colors.searchBarBg)
            ) {
                if (photos.size > 1) {
                    val pagerState = rememberPublicationCarouselPagerState(photos.size)
                    AutoScrollPublicationPagerEffect(
                        pagerState = pagerState,
                        imageCount = photos.size
                    )
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("boutique_photo_pager_${listing.id}")
                    ) { virtualPage ->
                        val slideIndex = publicationCarouselSlideIndex(virtualPage, photos.size)
                        val bitmap = remember(photos[slideIndex]) {
                            ImageCompressionHelper.decodeBase64ToBitmap(photos[slideIndex])?.asImageBitmap()
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = listing.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { onOpenPhotoPreview(slideIndex, cardBottomOnScreenPx) }
                                    .testTag("boutique_photo_${listing.id}_$slideIndex")
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = listing.title,
                                    tint = colors.recapLabel,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    val activeSlideIndex = publicationCarouselSlideIndex(pagerState.currentPage, photos.size)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                    ) {
                        repeat(photos.size) { idx ->
                            val active = activeSlideIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) colors.pureWhite
                                        else colors.pureWhite.copy(alpha = 0.5f)
                                    )
                            )
                        }
                    }
                } else if (photos.size == 1) {
                    val bitmap = remember(photos.first()) {
                        ImageCompressionHelper.decodeBase64ToBitmap(photos.first())?.asImageBitmap()
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = listing.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onOpenPhotoPreview(0, cardBottomOnScreenPx) }
                                .testTag("boutique_photo_${listing.id}_0")
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = listing.title,
                                tint = colors.recapLabel,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = listing.title,
                            tint = colors.recapLabel,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                if (isMine) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(2.dp)
                            .size(48.dp)
                            .testTag("delete_boutique_button_${listing.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.pureWhite.copy(alpha = 0.92f),
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_provider),
                                    tint = colors.locationPinRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            val hasAssociatedPartner = listing.associatedPartnerId.isNotBlank() &&
                listing.associatedPartnerName.isNotBlank()
            if (hasAssociatedPartner) {
                AssociatedPartnerRow(
                    partnerId = listing.associatedPartnerId,
                    partnerName = listing.associatedPartnerName,
                    partnerLogoBase64 = listing.associatedPartnerLogo,
                    publicPartners = publicPartners,
                    onOpenPartner = onOpenPartner,
                    compact = true,
                    testTagPrefix = "boutique_${listing.id}",
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 3.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCardDetailsClick)
                    .padding(
                        start = 10.dp,
                        end = 10.dp,
                        top = if (hasAssociatedPartner) 4.dp else 8.dp,
                        bottom = 8.dp
                    )
            ) {
                Text(
                    text = categoryBadge,
                    color = colors.boutiqueBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = listing.title,
                    color = colors.inkBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )

                if (listing.priceText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.inkBlack, fontWeight = FontWeight.Bold)) {
                                append("${stringResource(R.string.boutique_card_price_label)} ")
                            }
                            withStyle(SpanStyle(color = colors.priceGold, fontWeight = FontWeight.ExtraBold)) {
                                append(formatAmountWithCfa(listing.priceText))
                            }
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp)
                    )
                }

                val listingCategory = BoutiqueCategory.fromFirestore(listing.category)
                if ((listingCategory == BoutiqueCategory.IMMOBILIER ||
                        listingCategory == BoutiqueCategory.RESIDENCE ||
                        listingCategory == BoutiqueCategory.HOTEL) &&
                    (listing.propertyType.isNotBlank() || listing.location.isNotBlank())
                ) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = stringResource(R.string.cd_location_pin),
                            tint = colors.locationPinRed,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = listOf(listing.propertyType, listing.location)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            color = colors.cardSubtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = listing.description,
                    color = colors.cardSubtitle,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onMessageClick,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
                            .testTag("boutique_message_icon_${listing.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = stringResource(R.string.cd_boutique_message),
                            tint = colors.boutiqueBlue,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }

                if (listing.showWhatsapp) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onWhatsappClick,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
                                .testTag("boutique_whatsapp_icon_${listing.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.whatsappGreen,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubble,
                                        contentDescription = stringResource(R.string.cd_boutique_whatsapp),
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.CenterEnd,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onCallClick,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
                                .testTag("boutique_call_icon_${listing.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.pureBlack,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = stringResource(R.string.cd_boutique_call),
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(18.dp)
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

@Composable
private fun boutiqueBadgeLabel(listing: BoutiqueListing): String {
    return when (BoutiqueCategory.fromFirestore(listing.category)) {
        BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_badge_affiche)
        BoutiqueCategory.LOCATION -> stringResource(R.string.boutique_badge_location)
        BoutiqueCategory.VENTE -> stringResource(R.string.boutique_badge_vente)
        BoutiqueCategory.IMMOBILIER -> {
            val mode = ImmobilierTransactionMode.fromFirestore(listing.transactionType)
            if (mode == ImmobilierTransactionMode.A_VENDRE) {
                stringResource(R.string.boutique_badge_immo_vendre)
            } else {
                stringResource(R.string.boutique_badge_immo_louer)
            }
        }
        BoutiqueCategory.RESIDENCE -> stringResource(R.string.boutique_badge_residence)
        BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_badge_hotel)
        BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_badge_restaurant)
    }
}

@Composable
private fun BoutiqueListingDetailSheet(
    listing: BoutiqueListing,
    isMine: Boolean,
    existingConversation: Conversation?,
    initialExpandComposer: Boolean,
    isSendingMessage: Boolean,
    onDismiss: () -> Unit,
    onOpenExistingChat: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onCallOwner: () -> Unit,
    onOpenWhatsapp: () -> Unit,
    onOpenPhotoPreview: (Int, Int) -> Unit,
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onUpdateDescriptions: ((description: String, servicesInfo: String?, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onBoostFeedback: (String) -> Unit = {},
    onOpenBoostForm: ((PublicationBoostPayload, BoostAdPlatform) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showComposer by remember(listing.id, initialExpandComposer) {
        mutableStateOf(initialExpandComposer && !isMine)
    }
    var messageText by remember(listing.id) { mutableStateOf("") }
    var showEditDescriptionDialog by remember(listing.id) { mutableStateOf(false) }
    var showBoostDialog by remember(listing.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.pureWhite
    ) {
        val badgeLabel = boutiqueBadgeLabel(listing)
        val detailCat = BoutiqueCategory.fromFirestore(listing.category)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            if (isMine) {
                DiscreetTopBoostButton(
                    onClick = { showBoostDialog = true },
                    testTag = "boost_publication_button_boutique_${listing.id}"
                )
            }

            if (listing.photoDataList.isNotEmpty()) {
                PublicationDetailPhotoCarousel(
                    photos = listing.photoDataList,
                    contentDescription = listing.title,
                    categoryBadgeLabel = badgeLabel,
                    onOpenPhotoPreview = onOpenPhotoPreview,
                    photoHeight = 210.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (listing.associatedPartnerId.isNotBlank() && listing.associatedPartnerName.isNotBlank()) {
                AssociatedPartnerRow(
                    partnerId = listing.associatedPartnerId,
                    partnerName = listing.associatedPartnerName,
                    partnerLogoBase64 = listing.associatedPartnerLogo,
                    publicPartners = publicPartners,
                    onOpenPartner = { partnerId ->
                        onDismiss()
                        onOpenPartner(partnerId)
                    },
                    testTagPrefix = "boutique_detail_${listing.id}"
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            PublicationDetailHeaderBlock(
                title = listing.title,
                categoryBadgeWhenNoPhoto = if (listing.photoDataList.isEmpty()) badgeLabel else "",
                pricePrefix = if (listing.priceText.isNotBlank()) {
                    "${stringResource(R.string.boutique_card_price_label)} : "
                } else {
                    ""
                },
                priceValue = if (listing.priceText.isNotBlank()) {
                    formatAmountWithCfa(listing.priceText)
                } else {
                    ""
                },
                ownerName = listing.ownerName,
                trailingHeaderAction = if (isMine && onUpdateDescriptions != null) {
                    {
                        EditDescriptionSmallIconButton(
                            onClick = { showEditDescriptionDialog = true },
                            testTag = "boutique_detail_edit_description_button"
                        )
                    }
                } else {
                    null
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (listing.propertyType.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.HomeWork,
                        iconTint = colors.boutiqueBlue,
                        label = stringResource(R.string.boutique_label_immo_type),
                        value = listing.propertyType
                    )
                }
                if (detailCat == BoutiqueCategory.RESIDENCE || detailCat == BoutiqueCategory.HOTEL) {
                    if (listing.hasPassage && listing.passagePrice.isNotBlank()) {
                        PublicationDetailIconRow(
                            icon = Icons.Rounded.Payments,
                            iconTint = colors.brandOrange,
                            label = stringResource(R.string.boutique_label_passage_price),
                            value = formatAmountWithCfa(listing.passagePrice)
                        )
                    }
                    if (listing.hasJournee && listing.journeePrice.isNotBlank()) {
                        val journeeLabel = if (detailCat == BoutiqueCategory.RESIDENCE) {
                            "${stringResource(R.string.boutique_checkbox_nue_nuit)} (${stringResource(R.string.boutique_label_journee_price)})"
                        } else {
                            stringResource(R.string.boutique_label_journee_price)
                        }
                        PublicationDetailIconRow(
                            icon = Icons.Rounded.NightsStay,
                            iconTint = colors.brandOrange,
                            label = journeeLabel,
                            value = formatAmountWithCfa(listing.journeePrice)
                        )
                    }
                }
                if (listing.location.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.LocationOn,
                        iconTint = colors.locationPinRed,
                        label = stringResource(R.string.detail_label_location),
                        value = listing.location
                    )
                }
                if (listing.description.isNotBlank()) {
                    val descDetailLabel = if (detailCat == BoutiqueCategory.HOTEL) {
                        stringResource(R.string.boutique_label_hotel_desc)
                    } else {
                        stringResource(R.string.detail_label_desc_presentation)
                    }
                    PublicationDetailIconSection(
                        icon = Icons.Rounded.Description,
                        iconTint = colors.boutiqueBlue,
                        title = descDetailLabel,
                        body = listing.description
                    )
                }
                if (listing.servicesInfo.isNotBlank()) {
                    PublicationDetailIconSection(
                        icon = Icons.Rounded.RoomService,
                        iconTint = colors.brandOrange,
                        title = stringResource(R.string.boutique_label_hotel_services),
                        body = listing.servicesInfo
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            PublicationContactIconsRow(
                showMessage = !isMine,
                onMessageClick = {
                    if (existingConversation != null) {
                        onOpenExistingChat(existingConversation.id)
                    } else {
                        showComposer = !showComposer
                    }
                },
                showCallAndWhatsapp = listing.showWhatsapp,
                onCallClick = onCallOwner,
                onWhatsappClick = onOpenWhatsapp,
                websiteUrl = listing.socialLink,
                locationUrl = listing.locationLink,
                onOpenUrl = onOpenExternalUrl,
                messageTestTag = "boutique_detail_message_button",
                callTestTag = "boutique_detail_call_button",
                whatsappTestTag = "boutique_detail_whatsapp_button",
                websiteTestTag = "boutique_detail_${listing.id}_social_link_button",
                locationTestTag = "boutique_detail_${listing.id}_location_link_button"
            )

            if (isMine) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.searchBarBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.boutique_own_listing_notice),
                        color = colors.cardSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (showComposer) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.boutique_message_title, listing.ownerName.ifBlank { "l'annonceur" }),
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = {
                        Text(stringResource(R.string.boutique_message_placeholder))
                    },
                    trailingIcon = {
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.boutique_message_placeholder),
                            testTag = "boutique_message_input_audio_icon"
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        autoCorrectEnabled = true
                    ),
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.boutiqueBlue,
                        unfocusedBorderColor = colors.chatInputBorder,
                        focusedTextColor = colors.inkBlack,
                        unfocusedTextColor = colors.inkBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boutique_message_input")
                )
                FrenchCorrectionSuggestionBar(
                    text = messageText,
                    onApplyText = { messageText = it },
                    testTagPrefix = "boutique_message"
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onSendMessage(messageText) },
                    enabled = messageText.trim().isNotEmpty() && !isSendingMessage,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("boutique_send_message_button")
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
                            contentDescription = stringResource(R.string.cd_send_message),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.msg_send),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showEditDescriptionDialog && onUpdateDescriptions != null) {
        val detailCat = BoutiqueCategory.fromFirestore(listing.category)
        val descLabel = if (detailCat == BoutiqueCategory.HOTEL) {
            stringResource(R.string.boutique_label_hotel_desc)
        } else {
            stringResource(R.string.detail_label_desc_presentation)
        }
        val includeServicesField = detailCat == BoutiqueCategory.HOTEL || listing.servicesInfo.isNotBlank()
        val servicesLabel = stringResource(R.string.boutique_label_hotel_services)
        val fields = buildList {
            add(
                EditableDescriptionField(
                    key = "description",
                    label = "$descLabel *",
                    initialValue = listing.description,
                    minLength = 2,
                    maxLength = 1500,
                    minLines = 4
                )
            )
            if (includeServicesField) {
                add(
                    EditableDescriptionField(
                        key = "servicesInfo",
                        label = if (detailCat == BoutiqueCategory.HOTEL) "$servicesLabel *" else servicesLabel,
                        initialValue = listing.servicesInfo,
                        minLength = if (detailCat == BoutiqueCategory.HOTEL) 2 else 0,
                        maxLength = 1000,
                        minLines = 3
                    )
                )
            }
        }
        EditPublicationDescriptionDialog(
            publicationTitle = listing.title,
            fields = fields,
            onDismiss = { showEditDescriptionDialog = false },
            onSave = { values, onDone ->
                onUpdateDescriptions(
                    values["description"].orEmpty(),
                    if (includeServicesField) values["servicesInfo"].orEmpty() else null,
                    onDone
                )
            }
        )
    }

    if (showBoostDialog) {
        val payload = listing.toBoostPayload()
        BoostPublicationDialog(
            payload = payload,
            onDismiss = { showBoostDialog = false },
            onFeedback = onBoostFeedback,
            onSelectPlatform = onOpenBoostForm?.let { opener ->
                { platform -> opener(payload, platform) }
            }
        )
    }
}
