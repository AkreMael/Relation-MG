@file:OptIn(ExperimentalFoundationApi::class)

package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.Conversation
import com.example.data.ImageCompressionHelper
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PublicationBoostPayload
import com.example.data.PublicationWhatsappSharePayload
import com.example.data.detectLinkPlatformLabel
import com.example.data.formatAmountWithCfa
import com.example.data.isExpired
import com.example.data.normalizeExternalUrl
import com.example.data.rememberCurrentEpochMs
import com.example.data.toBoostPayload
import com.example.data.toWhatsappSharePayload
import com.example.ui.components.AssociatedPartnerRow
import com.example.ui.components.BackPillButton
import com.example.ui.components.BoostPublicationDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DiscreetTopBoostButton
import com.example.ui.components.EditDescriptionSmallIconButton
import com.example.ui.components.EditPublicationDescriptionDialog
import com.example.ui.components.EditableDescriptionField
import com.example.ui.components.FrenchCorrectionSuggestionBar
import com.example.ui.components.PageContainer
import com.example.ui.components.PublicationContactIconsRow
import com.example.ui.components.PublicationDetailHeaderBlock
import com.example.ui.components.PublicationDetailIconRow
import com.example.ui.components.PublicationDetailIconSection
import com.example.ui.components.PublicationDetailPhotoCarousel
import com.example.ui.components.PublicationExpiredPublicOverlay
import com.example.ui.components.rememberExtraDetailIconAndTint
import com.example.ui.theme.LocalRelationColors

@Composable
fun PartnersDirectoryScreen(
    partnersState: StreamUiState<List<PartnerPublicProfile>>,
    onBack: () -> Unit,
    onSelectPartner: (PartnerPublicProfile) -> Unit,
    onBecomePartnerClick: () -> Unit
) {
    val colors = LocalRelationColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<PartnerActivityType?>(null) }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_menu,
        bottomBackdropAlpha = 0.34f,
        bottomBackdropOverlayBottomAlpha = 0.14f,
        bottomBackdropHeightFraction = 0.45f
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BackPillButton(onClick = onBack)
                    OutlinedButton(
                        onClick = onBecomePartnerClick,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, colors.pureWhite),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.pureWhite.copy(alpha = 0.18f),
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "Devenir partenaire",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.partners_directory_title),
                    color = colors.pureWhite,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    ),
                    modifier = Modifier.testTag("partners_directory_title")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.partners_directory_search), fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.pureWhite,
                        unfocusedContainerColor = colors.pureWhite,
                        focusedBorderColor = colors.boutiqueBlue,
                        unfocusedBorderColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partners_directory_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("Tous") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.boutiqueBlue,
                            selectedLabelColor = colors.pureWhite,
                            containerColor = colors.pureWhite,
                            labelColor = colors.inkBlack
                        )
                    )
                    PartnerActivityType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedFilter == type,
                            onClick = { selectedFilter = if (selectedFilter == type) null else type },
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

                Spacer(modifier = Modifier.height(10.dp))

                when (partnersState) {
                    StreamUiState.Loading -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            CircularProgressIndicator(color = colors.pureWhite)
                        }
                    }
                    is StreamUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.pureWhite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = partnersState.message,
                                color = colors.errorBorder,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                    is StreamUiState.Success -> {
                        val queryLower = searchQuery.trim().lowercase()
                        val filtered = partnersState.data.filter { partner ->
                            val matchesFilter = selectedFilter == null ||
                                partner.activityType == selectedFilter?.firestoreValue
                            val matchesQuery = queryLower.isBlank() ||
                                partner.companyName.lowercase().contains(queryLower) ||
                                partner.activityLabel.lowercase().contains(queryLower) ||
                                partner.city.lowercase().contains(queryLower) ||
                                partner.publicDescription.lowercase().contains(queryLower) ||
                                partner.offeredServices.lowercase().contains(queryLower) ||
                                partner.offeredProducts.lowercase().contains(queryLower)
                            matchesFilter && matchesQuery
                        }
                        if (filtered.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.pureWhite,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = colors.brandOrange,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.partners_directory_empty),
                                        color = colors.cardSubtitle,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 28.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("partners_directory_list")
                            ) {
                                items(filtered, key = { it.partnerId }) { partner ->
                                    PartnerDirectoryCard(
                                        partner = partner,
                                        onClick = { onSelectPartner(partner) }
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
private fun PartnerDirectoryCard(
    partner: PartnerPublicProfile,
    onClick: () -> Unit
) {
    val colors = LocalRelationColors.current
    val activityEnum = PartnerActivityType.fromFirestore(partner.activityType)
    val logoBitmap = remember(partner.logoBase64) {
        if (partner.logoBase64.isBlank()) null
        else ImageCompressionHelper.decodeBase64ToBitmap(partner.logoBase64)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.pureWhite,
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("partner_card_${partner.partnerId}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.brandOrange.copy(alpha = 0.14f),
                    modifier = Modifier.size(62.dp)
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = "Logo ${partner.companyName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (activityEnum) {
                                    PartnerActivityType.ENTREPRISE -> Icons.Rounded.Business
                                    PartnerActivityType.AGENCE_IMMOBILIERE -> Icons.Rounded.Apartment
                                    PartnerActivityType.AGENCE_AUTOMOBILE -> Icons.Rounded.DirectionsCar
                                    PartnerActivityType.AUTRE -> Icons.Rounded.WorkOutline
                                },
                                contentDescription = null,
                                tint = colors.brandOrange,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = partner.companyName,
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Partenaire officiel",
                            tint = colors.boutiqueBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = partner.activityLabel.ifBlank { activityEnum.shortLabel },
                        color = colors.boutiqueBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = colors.locationPinRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = partner.city,
                            color = colors.cardSubtitle,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }

            if (partner.publicDescription.isNotBlank()) {
                Text(
                    text = partner.publicDescription,
                    color = colors.inkBlack,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (partner.offeredServices.isNotBlank()) {
                Text(
                    text = "Services : ${partner.offeredServices}",
                    color = colors.cardSubtitle,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (partner.offeredProducts.isNotBlank()) {
                Text(
                    text = "Offres & biens : ${partner.offeredProducts}",
                    color = colors.cardSubtitle,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (partner.spaceEnabled) {
                    Surface(
                        shape = CircleShape,
                        color = colors.greenPrimary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Espace offres actif",
                            color = colors.greenDark,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Voir la fiche & offres",
                        color = colors.brandOrange,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = colors.brandOrange,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PartnerDetailScreen(
    partner: PartnerPublicProfile?,
    publicationsState: StreamUiState<List<PartnerPublication>>,
    onSelectPartnerForStream: () -> Unit,
    onBack: () -> Unit,
    onCallPhone: (String) -> Unit,
    onWhatsappPhone: (String) -> Unit,
    onOpenGmailEmail: (String, String) -> Unit,
    onOpenWebsiteUrl: (String) -> Unit,
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    currentUserId: String = "",
    conversations: List<Conversation> = emptyList(),
    isSendingMessage: Boolean = false,
    onOpenInbox: () -> Unit = {},
    onOpenConversation: (String) -> Unit = {},
    onSendPublicationMessage: (PartnerPublication, String, () -> Unit) -> Unit = { _, _, _ -> },
    onWhatsappPublication: ((phone: String, publicationTitle: String) -> Unit)? = null,
    onWhatsappPublicationShare: ((PublicationWhatsappSharePayload) -> Unit)? = null,
    isAdmin: Boolean = false,
    onDeletePublication: (String) -> Unit = {},
    onUpdatePublicationDescription: ((publicationId: String, description: String, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onUpdatePartnerDescriptions: ((partnerId: String, publicDescription: String, offeredServices: String, offeredProducts: String, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onBoostFeedback: (String) -> Unit = {},
    onOpenBoostForm: ((PublicationBoostPayload, BoostAdPlatform) -> Unit)? = null
) {
    LaunchedEffect(partner?.partnerId) {
        onSelectPartnerForStream()
    }

    val colors = LocalRelationColors.current
    var previewPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var pubForMessageComposer by remember { mutableStateOf<PartnerPublication?>(null) }
    var pubMessageText by remember { mutableStateOf("") }
    var pubPendingDelete by remember { mutableStateOf<PartnerPublication?>(null) }
    var pubForEditDescription by remember { mutableStateOf<PartnerPublication?>(null) }
    var editedPubDescriptions by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var showEditPartnerDescriptions by remember { mutableStateOf(false) }
    var editedPartnerDescriptions by remember { mutableStateOf<Map<String, Triple<String, String, String>>>(emptyMap()) }
    var boostTargetPayload by remember { mutableStateOf<PublicationBoostPayload?>(null) }
    val nowMs = rememberCurrentEpochMs()

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_menu,
        bottomBackdropAlpha = 0.32f,
        bottomBackdropOverlayBottomAlpha = 0.14f,
        bottomBackdropHeightFraction = 0.45f
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
            ) {
                BackPillButton(onClick = onBack)

                Spacer(modifier = Modifier.height(14.dp))

                if (partner == null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.pureWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Fiche partenaire introuvable ou désactivée.",
                            color = colors.cardSubtitle,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    val partnerEdit = editedPartnerDescriptions[partner.partnerId]
                    val displayPartner = if (
                        partnerEdit != null &&
                        (
                            partner.publicDescription != partnerEdit.first ||
                                partner.offeredServices != partnerEdit.second ||
                                partner.offeredProducts != partnerEdit.third
                            )
                    ) {
                        partner.copy(
                            publicDescription = partnerEdit.first,
                            offeredServices = partnerEdit.second,
                            offeredProducts = partnerEdit.third
                        )
                    } else {
                        partner
                    }
                    val isMinePartner = currentUserId.isNotBlank() && displayPartner.ownerUid == currentUserId
                    val logoBitmap = remember(displayPartner.logoBase64) {
                        if (displayPartner.logoBase64.isBlank()) null
                        else ImageCompressionHelper.decodeBase64ToBitmap(displayPartner.logoBase64)
                    }
                    val activityEnum = PartnerActivityType.fromFirestore(displayPartner.activityType)
                    val resolvedActivityLabel = displayPartner.activityLabel.ifBlank { activityEnum.title }
                    var isPartnerInfoExpanded by rememberSaveable(displayPartner.partnerId) { mutableStateOf(false) }
                    val infoArrowRotation by animateFloatAsState(
                        targetValue = if (isPartnerInfoExpanded) 180f else 0f,
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                        label = "partner_info_arrow_rotation"
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.pureWhite,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isMinePartner) {
                                DiscreetTopBoostButton(
                                    onClick = {
                                        boostTargetPayload = displayPartner.toBoostPayload(resolvedActivityLabel)
                                    },
                                    testTag = "boost_publication_button_partner_profile_${displayPartner.partnerId}",
                                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 50.dp)
                                    .clickable { isPartnerInfoExpanded = !isPartnerInfoExpanded }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("partner_detail_info_toggle_header")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.brandOrange.copy(alpha = 0.14f),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    if (logoBitmap != null) {
                                        Image(
                                            bitmap = logoBitmap.asImageBitmap(),
                                            contentDescription = "Logo ${partner.companyName}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { previewPhotoBase64 = partner.logoBase64 }
                                        )
                                    } else {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Storefront,
                                                contentDescription = null,
                                                tint = colors.brandOrange,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = partner.companyName,
                                        color = colors.inkBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.5.sp
                                        ),
                                        modifier = Modifier.testTag("partner_detail_company_name")
                                    )
                                    val compactSummary = remember(resolvedActivityLabel, partner.city) {
                                        listOf(resolvedActivityLabel, partner.city)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                    }
                                    if (compactSummary.isNotBlank()) {
                                        Text(
                                            text = compactSummary,
                                            color = colors.boutiqueBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (isPartnerInfoExpanded) {
                                            stringResource(R.string.partner_info_collapse_hint)
                                        } else {
                                            stringResource(R.string.partner_info_expand_hint)
                                        },
                                        color = colors.cardSubtitle,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = colors.brandOrange.copy(alpha = 0.12f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = stringResource(
                                                if (isPartnerInfoExpanded) {
                                                    R.string.cd_collapse_partner_info
                                                } else {
                                                    R.string.cd_expand_partner_info
                                                }
                                            ),
                                            tint = colors.brandOrange,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer { rotationZ = infoArrowRotation }
                                                .testTag("partner_detail_info_toggle_arrow")
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isPartnerInfoExpanded,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 160))
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                                        .testTag("partner_detail_expanded_content")
                                ) {
                                    HorizontalDivider(color = colors.recapDivider)

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = resolvedActivityLabel,
                                                color = colors.boutiqueBlue,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp
                                            )
                                            if (displayPartner.city.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocationOn,
                                                        contentDescription = null,
                                                        tint = colors.locationPinRed,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = displayPartner.city,
                                                        color = colors.cardSubtitle,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            }
                                        }
                                        if (isMinePartner && onUpdatePartnerDescriptions != null) {
                                            EditDescriptionSmallIconButton(
                                                onClick = { showEditPartnerDescriptions = true },
                                                testTag = "partner_profile_edit_description_button"
                                            )
                                        }
                                    }

                                    if (displayPartner.publicDescription.isNotBlank()) {
                                        Text(
                                            text = "Présentation",
                                            color = colors.recapLabel,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            text = displayPartner.publicDescription,
                                            color = colors.inkBlack,
                                            fontSize = 14.5.sp,
                                            lineHeight = 21.sp
                                        )
                                    }

                                    if (displayPartner.offeredServices.isNotBlank()) {
                                        Text(
                                            text = "Services proposés",
                                            color = colors.recapLabel,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            text = displayPartner.offeredServices,
                                            color = colors.inkBlack,
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp
                                        )
                                    }

                                    if (displayPartner.offeredProducts.isNotBlank()) {
                                        Text(
                                            text = "Produits & biens proposés",
                                            color = colors.recapLabel,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            text = displayPartner.offeredProducts,
                                            color = colors.inkBlack,
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp
                                        )
                                    }

                                    partner.publicExtraFields.forEach { (label, value) ->
                                        if (value.isNotBlank()) {
                                            Column {
                                                Text(
                                                    text = label,
                                                    color = colors.recapLabel,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp
                                                )
                                                Text(
                                                    text = value,
                                                    color = colors.inkBlack,
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }
                                    }

                                    if (partner.otherContacts.isNotBlank()) {
                                        Text(
                                            text = "Autres contacts : ${partner.otherContacts}",
                                            color = colors.cardSubtitle,
                                            fontSize = 13.sp
                                        )
                                    }

                                    HorizontalDivider(color = colors.recapDivider)

                                    // Visitor-authorized Contact Buttons
                                    if (partner.publicPhone.isNotBlank()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Button(
                                                onClick = { onCallPhone(partner.publicPhone) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.inkBlack,
                                                    contentColor = colors.pureWhite
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("partner_detail_call_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Call,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Appeler", fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = {
                                                    if (onWhatsappPublicationShare != null) {
                                                        onWhatsappPublicationShare(
                                                            partner.toWhatsappSharePayload(resolvedActivityLabel)
                                                        )
                                                    } else {
                                                        onWhatsappPhone(partner.publicPhone)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.whatsappGreen,
                                                    contentColor = colors.pureWhite
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("partner_detail_whatsapp_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Chat,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("WhatsApp", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    // Gmail button rendered ONLY when partner explicitly authorized public display
                                    if (partner.allowPublicGmail && partner.publicGmail.isNotBlank()) {
                                        Button(
                                            onClick = { onOpenGmailEmail(partner.publicGmail, partner.companyName) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.boutiqueBlue,
                                                contentColor = colors.pureWhite
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("partner_detail_gmail_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Email,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${stringResource(R.string.partner_contact_gmail_cta)} (${partner.publicGmail})",
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    val normalizedWebsite = remember(partner.website) {
                                        normalizeExternalUrl(partner.website)
                                    }
                                    if (normalizedWebsite != null) {
                                        val websiteLabel = remember(normalizedWebsite) {
                                            detectLinkPlatformLabel(normalizedWebsite)
                                        }
                                        OutlinedButton(
                                            onClick = { onOpenWebsiteUrl(normalizedWebsite) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("partner_detail_website_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Language,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = websiteLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Publications & Offres de ${partner.companyName}",
                        color = colors.pureWhite,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    when (publicationsState) {
                        StreamUiState.Loading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                CircularProgressIndicator(color = colors.pureWhite)
                            }
                        }
                        is StreamUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.pureWhite,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = publicationsState.message,
                                    color = colors.errorBorder,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        is StreamUiState.Success -> {
                            if (publicationsState.data.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.pureWhite,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Aucune offre publiée pour le moment par ce partenaire.",
                                        color = colors.cardSubtitle,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    publicationsState.data.forEach { pub ->
                                        val isMinePub = currentUserId.isNotBlank() && pub.ownerUid == currentUserId
                                        val isPubExpired = pub.isExpired(nowMs)
                                        val existingConv = if (currentUserId.isBlank()) null else {
                                            conversations.firstOrNull { conv ->
                                                pub.ownerUid in conv.participantUids &&
                                                    currentUserId in conv.participantUids
                                            }
                                        }
                                        val contactPhone = pub.contactPhone
                                            .ifBlank { pub.ownerPhone }
                                            .ifBlank { partner.publicPhone }
                                        val localPubEdit = editedPubDescriptions[pub.id]
                                        val displayPub = if (localPubEdit != null && pub.description != localPubEdit) {
                                            pub.copy(description = localPubEdit)
                                        } else {
                                            pub
                                        }
                                        if (isPubExpired) {
                                            PublicationExpiredPublicOverlay(
                                                cornerShape = RoundedCornerShape(18.dp),
                                                tagSuffix = "partner_pub_${displayPub.id}"
                                            ) {
                                                PublicPartnerPublicationCard(
                                                    publication = displayPub,
                                                    onPhotoClick = {},
                                                    onMessageClick = {},
                                                    onWhatsappClick = {},
                                                    onCallClick = {},
                                                    publicPartners = publicPartners,
                                                    onOpenPartner = {},
                                                    onOpenExternalUrl = {}
                                                )
                                            }
                                        } else {
                                            PublicPartnerPublicationCard(
                                                publication = displayPub,
                                                onPhotoClick = { b64 -> previewPhotoBase64 = b64 },
                                                onMessageClick = {
                                                    if (isMinePub) {
                                                        onOpenInbox()
                                                    } else if (existingConv != null) {
                                                        onOpenConversation(existingConv.id)
                                                    } else {
                                                        pubMessageText = ""
                                                        pubForMessageComposer = displayPub
                                                    }
                                                },
                                                onWhatsappClick = {
                                                    if (onWhatsappPublicationShare != null) {
                                                        onWhatsappPublicationShare(
                                                            displayPub.toWhatsappSharePayload(
                                                                fallbackPhone = displayPartner.publicPhone,
                                                                fallbackCompanyName = displayPartner.companyName
                                                            )
                                                        )
                                                    } else if (onWhatsappPublication != null) {
                                                        val pubTitle = displayPub.title
                                                            .ifBlank { displayPub.categoryTag }
                                                            .ifBlank { displayPartner.companyName }
                                                        onWhatsappPublication(contactPhone, pubTitle)
                                                    } else {
                                                        onWhatsappPhone(contactPhone)
                                                    }
                                                },
                                                onCallClick = { onCallPhone(contactPhone) },
                                                publicPartners = publicPartners,
                                                onOpenPartner = onOpenPartner,
                                                onOpenExternalUrl = onOpenWebsiteUrl,
                                                canDelete = isMinePub || isAdmin,
                                                onDeleteClick = { pubPendingDelete = displayPub },
                                                isMine = isMinePub,
                                                onEditDescriptionClick = if (isMinePub && onUpdatePublicationDescription != null) {
                                                    { pubForEditDescription = displayPub }
                                                } else {
                                                    null
                                                },
                                                onBoostClick = if (isMinePub) {
                                                    {
                                                        boostTargetPayload = displayPub.toBoostPayload(
                                                            fallbackPhone = displayPartner.publicPhone,
                                                            fallbackCompanyName = displayPartner.companyName
                                                        )
                                                    }
                                                } else {
                                                    null
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(36.dp))
            }
        }
    }

    if (previewPhotoBase64 != null) {
        val bmp = remember(previewPhotoBase64) {
            previewPhotoBase64?.let { ImageCompressionHelper.decodeBase64ToBitmap(it) }
        }
        Dialog(
            onDismissRequest = { previewPhotoBase64 = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable { previewPhotoBase64 = null }
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pureWhite,
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                ) {
                    Box {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Aperçu de l'offre",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(360.dp)
                            )
                        }
                        IconButton(
                            onClick = { previewPhotoBase64 = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fermer l'image",
                                tint = colors.pureWhite
                            )
                        }
                    }
                }
            }
        }
    }

    val composerTarget = pubForMessageComposer
    if (composerTarget != null) {
        AlertDialog(
            onDismissRequest = { if (!isSendingMessage) pubForMessageComposer = null },
            containerColor = colors.pureWhite,
            titleContentColor = colors.inkBlack,
            textContentColor = colors.inkBlack,
            title = {
                Text(
                    text = stringResource(
                        R.string.prof_study_message_title,
                        composerTarget.companyName.ifBlank { composerTarget.title }
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = pubMessageText,
                        onValueChange = { pubMessageText = it },
                        placeholder = { Text(stringResource(R.string.partner_pub_message_placeholder)) },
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
                            .testTag("partner_pub_message_input")
                    )
                    FrenchCorrectionSuggestionBar(
                        text = pubMessageText,
                        onApplyText = { pubMessageText = it },
                        testTagPrefix = "partner_pub_message"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendPublicationMessage(composerTarget, pubMessageText) {
                            pubForMessageComposer = null
                            pubMessageText = ""
                        }
                    },
                    enabled = pubMessageText.trim().isNotEmpty() && !isSendingMessage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("partner_pub_send_message_button")
                ) {
                    if (isSendingMessage) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.msg_send), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pubForMessageComposer = null },
                    enabled = !isSendingMessage,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.apercu_detail_close), color = colors.inkBlack)
                }
            },
            modifier = Modifier.testTag("partner_pub_message_dialog")
        )
    }

    pubPendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.apercu_delete_title),
            message = stringResource(R.string.refused_delete_dialog_message),
            onConfirm = {
                pubPendingDelete = null
                onDeletePublication(target.id)
            },
            onDismiss = { pubPendingDelete = null },
            dialogTag = "public_partner_pub_delete_dialog"
        )
    }

    val editPub = pubForEditDescription
    if (editPub != null && onUpdatePublicationDescription != null) {
        EditPublicationDescriptionDialog(
            publicationTitle = editPub.title,
            fields = listOf(
                EditableDescriptionField(
                    key = "description",
                    label = "${stringResource(R.string.detail_label_desc_presentation)} *",
                    initialValue = editPub.description,
                    minLength = 2,
                    maxLength = 1500,
                    minLines = 4
                )
            ),
            onDismiss = { pubForEditDescription = null },
            onSave = { values, onDone ->
                val newDesc = values["description"].orEmpty()
                onUpdatePublicationDescription(editPub.id, newDesc) { ok ->
                    if (ok) {
                        editedPubDescriptions = editedPubDescriptions + (editPub.id to newDesc.trim())
                    }
                    onDone(ok)
                }
            }
        )
    }

    if (showEditPartnerDescriptions && partner != null && onUpdatePartnerDescriptions != null) {
        val partnerEdit = editedPartnerDescriptions[partner.partnerId]
        val currentDesc = partnerEdit?.first ?: partner.publicDescription
        val currentServices = partnerEdit?.second ?: partner.offeredServices
        val currentProducts = partnerEdit?.third ?: partner.offeredProducts
        EditPublicationDescriptionDialog(
            publicationTitle = partner.companyName,
            fields = listOf(
                EditableDescriptionField(
                    key = "publicDescription",
                    label = "${stringResource(R.string.detail_label_desc_presentation)} *",
                    initialValue = currentDesc,
                    minLength = 2,
                    maxLength = 1500,
                    minLines = 4
                ),
                EditableDescriptionField(
                    key = "offeredServices",
                    label = "Services proposés",
                    initialValue = currentServices,
                    minLength = 0,
                    maxLength = 1000,
                    minLines = 3
                ),
                EditableDescriptionField(
                    key = "offeredProducts",
                    label = "Produits & biens proposés",
                    initialValue = currentProducts,
                    minLength = 0,
                    maxLength = 1000,
                    minLines = 3
                )
            ),
            onDismiss = { showEditPartnerDescriptions = false },
            onSave = { values, onDone ->
                val newDesc = values["publicDescription"].orEmpty()
                val newServices = values["offeredServices"].orEmpty()
                val newProducts = values["offeredProducts"].orEmpty()
                onUpdatePartnerDescriptions(
                    partner.partnerId,
                    newDesc,
                    newServices,
                    newProducts
                ) { ok ->
                    if (ok) {
                        editedPartnerDescriptions = editedPartnerDescriptions +
                            (partner.partnerId to Triple(newDesc.trim(), newServices.trim(), newProducts.trim()))
                    }
                    onDone(ok)
                }
            }
        )
    }

    val currentBoostPayload = boostTargetPayload
    if (currentBoostPayload != null) {
        BoostPublicationDialog(
            payload = currentBoostPayload,
            onDismiss = { boostTargetPayload = null },
            onFeedback = onBoostFeedback,
            onSelectPlatform = onOpenBoostForm?.let { opener ->
                { platform -> opener(currentBoostPayload, platform) }
            }
        )
    }
}

@Composable
private fun PublicPartnerPublicationCard(
    publication: PartnerPublication,
    onPhotoClick: (String) -> Unit,
    onMessageClick: () -> Unit,
    onWhatsappClick: () -> Unit,
    onCallClick: () -> Unit,
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    canDelete: Boolean = false,
    onDeleteClick: () -> Unit = {},
    isMine: Boolean = false,
    onEditDescriptionClick: (() -> Unit)? = null,
    onBoostClick: (() -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    val badgeLabel = publication.categoryTag.ifBlank {
        PartnerActivityType.fromFirestore(publication.activityType).title
    }
    val formattedPrice = if (publication.hasPrice && publication.priceText.isNotBlank()) {
        formatAmountWithCfa(publication.priceText)
    } else {
        ""
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.pureWhite,
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("public_partner_publication_${publication.id}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
            if (isMine && onBoostClick != null) {
                DiscreetTopBoostButton(
                    onClick = onBoostClick,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier.padding(end = if (canDelete) 44.dp else 0.dp),
                    testTag = "boost_publication_button_partner_pub_${publication.id}"
                )
            }
            if (publication.photoDataList.isNotEmpty()) {
                PublicationDetailPhotoCarousel(
                    photos = publication.photoDataList,
                    contentDescription = publication.title,
                    categoryBadgeLabel = badgeLabel,
                    onOpenPhotoPreview = { pageIdx, _ ->
                        val encoded = publication.photoDataList.getOrNull(pageIdx)
                        if (encoded != null) onPhotoClick(encoded)
                    },
                    photoHeight = 195.dp
                )
            }

            if (publication.associatedPartnerId.isNotBlank() && publication.associatedPartnerName.isNotBlank()) {
                AssociatedPartnerRow(
                    partnerId = publication.associatedPartnerId,
                    partnerName = publication.associatedPartnerName,
                    partnerLogoBase64 = publication.associatedPartnerLogo,
                    publicPartners = publicPartners,
                    onOpenPartner = onOpenPartner,
                    compact = true,
                    testTagPrefix = "partner_pub_${publication.id}"
                )
            }

            PublicationDetailHeaderBlock(
                title = publication.title,
                categoryBadgeWhenNoPhoto = if (publication.photoDataList.isEmpty()) badgeLabel else "",
                pricePrefix = if (formattedPrice.isNotEmpty()) {
                    "${stringResource(R.string.boutique_card_price_label)} : "
                } else {
                    ""
                },
                priceValue = formattedPrice,
                priceTestTag = if (formattedPrice.isNotEmpty()) {
                    "partner_pub_price_badge_${publication.id}"
                } else {
                    null
                },
                ownerName = publication.companyName,
                trailingHeaderAction = if (isMine && onEditDescriptionClick != null) {
                    {
                        EditDescriptionSmallIconButton(
                            onClick = onEditDescriptionClick,
                            testTag = "partner_pub_edit_description_${publication.id}"
                        )
                    }
                } else {
                    null
                }
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (publication.city.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.LocationOn,
                        iconTint = colors.locationPinRed,
                        label = stringResource(R.string.detail_label_location),
                        value = publication.city
                    )
                }
                if (publication.description.isNotBlank()) {
                    PublicationDetailIconSection(
                        icon = Icons.Rounded.Description,
                        iconTint = colors.boutiqueBlue,
                        title = stringResource(R.string.detail_label_desc_presentation),
                        body = publication.description
                    )
                }
                publication.extraDetails.forEach { (k, v) ->
                    if (v.isNotBlank()) {
                        val (icon, tint) = rememberExtraDetailIconAndTint(k)
                        if (v.length > 55) {
                            PublicationDetailIconSection(
                                icon = icon,
                                iconTint = tint,
                                title = k,
                                body = v
                            )
                        } else {
                            PublicationDetailIconRow(
                                icon = icon,
                                iconTint = tint,
                                label = k,
                                value = v
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            PublicationContactIconsRow(
                showMessage = true,
                onMessageClick = onMessageClick,
                showCallAndWhatsapp = publication.showWhatsapp,
                onCallClick = onCallClick,
                onWhatsappClick = onWhatsappClick,
                websiteUrl = publication.socialLink,
                locationUrl = publication.locationLink,
                onOpenUrl = onOpenExternalUrl,
                messageTestTag = "partner_pub_message_button_${publication.id}",
                callTestTag = "partner_pub_call_button_${publication.id}",
                whatsappTestTag = "partner_pub_whatsapp_button_${publication.id}",
                websiteTestTag = "partner_pub_detail_${publication.id}_social_link_button",
                locationTestTag = "partner_pub_detail_${publication.id}_location_link_button"
            )
            }

            if (canDelete) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(48.dp)
                        .testTag("public_partner_pub_delete_${publication.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.pureWhite.copy(alpha = 0.92f),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = colors.errorBorder,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
