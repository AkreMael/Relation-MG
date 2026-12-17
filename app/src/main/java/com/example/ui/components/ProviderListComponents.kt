@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.Conversation
import com.example.data.ImageCompressionHelper
import com.example.data.PartnerPublicProfile
import com.example.data.PublicationBoostPayload
import com.example.data.ServiceProvider
import com.example.data.toBoostPayload
import com.example.ui.theme.LocalRelationColors
import kotlin.math.roundToInt

@Composable
fun ProviderSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.searchBarBg,
        shadowElevation = 2.dp,
        modifier = modifier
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
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.apercu_search_placeholder),
                        color = colors.recapLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp)
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(colors.inkBlack),
                    textStyle = TextStyle(
                        color = colors.inkBlack,
                        fontSize = 15.5.sp,
                        fontFamily = MaterialTheme.typography.bodyMedium.fontFamily
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.apercu_detail_close),
                        tint = colors.inkBlack,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ProviderPresentationCard(
    provider: ServiceProvider,
    isMine: Boolean,
    onOpenPhotoPreview: (Int, Int) -> Unit,
    onRequestDelete: () -> Unit,
    onShowDetails: () -> Unit,
    onChatClick: () -> Unit,
    onToggleOnline: () -> Unit,
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    onWhatsappClick: () -> Unit = {},
    onCallClick: () -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val photos = provider.photoDataList
    val hostView = LocalView.current
    var cardBottomOnScreenPx by remember { mutableIntStateOf(0) }

    Surface(
        shape = RoundedCornerShape(20.dp),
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
            .testTag("provider_card_${provider.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.peachFill)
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
                            .testTag("provider_photo_pager_${provider.id}")
                    ) { virtualPage ->
                        val slideIndex = publicationCarouselSlideIndex(virtualPage, photos.size)
                        val encoded = photos[slideIndex]
                        val bitmap = remember(encoded) {
                            ImageCompressionHelper.decodeBase64ToBitmap(encoded)?.asImageBitmap()
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = provider.nom,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { onOpenPhotoPreview(slideIndex, cardBottomOnScreenPx) }
                                    .testTag("provider_photo_${provider.id}_$slideIndex")
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = provider.nom,
                                    tint = colors.dropzoneIconTint,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }
                    }

                    val activeSlideIndex = publicationCarouselSlideIndex(pagerState.currentPage, photos.size)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        repeat(photos.size) { idx ->
                            val active = activeSlideIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) colors.pureWhite
                                        else colors.pureWhite.copy(alpha = 0.45f)
                                    )
                            )
                        }
                    }
                } else if (photos.size == 1) {
                    val encoded = photos.first()
                    val bitmap = remember(encoded) {
                        ImageCompressionHelper.decodeBase64ToBitmap(encoded)?.asImageBitmap()
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = provider.nom,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { onOpenPhotoPreview(0, cardBottomOnScreenPx) }
                                .testTag("provider_photo_${provider.id}_0")
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = provider.nom,
                                tint = colors.dropzoneIconTint,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = provider.nom,
                            tint = colors.dropzoneIconTint,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }

                if (isMine) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .size(48.dp)
                            .testTag("delete_provider_button_${provider.id}")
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
                                    contentDescription = stringResource(R.string.cd_delete_provider),
                                    tint = colors.locationPinRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (provider.isOnline) colors.greenPrimary else colors.offlineBadgeBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (provider.isOnline) {
                            stringResource(R.string.apercu_online_label)
                        } else {
                            stringResource(R.string.apercu_offline_label)
                        },
                        color = colors.pureWhite,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (provider.associatedPartnerId.isNotBlank() && provider.associatedPartnerName.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                AssociatedPartnerRow(
                    partnerId = provider.associatedPartnerId,
                    partnerName = provider.associatedPartnerName,
                    partnerLogoBase64 = provider.associatedPartnerLogo,
                    publicPartners = publicPartners,
                    onOpenPartner = onOpenPartner,
                    compact = true,
                    testTagPrefix = "provider_${provider.id}"
                )
                Spacer(modifier = Modifier.height(4.dp))
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onShowDetails)
                        .padding(vertical = 2.dp)
                        .testTag("provider_info_text_${provider.id}")
                ) {
                    Text(
                        text = provider.nom,
                        color = colors.inkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = provider.metier.ifBlank { provider.domaine },
                        color = colors.greenPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = stringResource(R.string.cd_location_pin),
                            tint = colors.locationPinRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = provider.ville,
                            color = colors.cardSubtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp)
                        )
                    }
                }

                if (!provider.showWhatsapp) {
                    IconButton(
                        onClick = onChatClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("provider_chat_icon_${provider.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = stringResource(R.string.cd_contact_message),
                            tint = colors.chatIconDark,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                TextButton(
                    onClick = onShowDetails,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("show_details_button_${provider.id}")
                ) {
                    Text(
                        text = stringResource(R.string.apercu_show_details),
                        color = colors.brandOrange,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    )
                }
            }

            if (provider.showWhatsapp) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onChatClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("provider_chat_icon_${provider.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = stringResource(R.string.cd_contact_message),
                            tint = colors.chatIconDark,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(
                        onClick = onWhatsappClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("provider_whatsapp_icon_${provider.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.whatsappGreen,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubble,
                                    contentDescription = stringResource(R.string.cd_contact_whatsapp),
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onCallClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("provider_call_icon_${provider.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.pureBlack,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = stringResource(R.string.cd_contact_call),
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isMine) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.apercu_your_listing),
                        color = colors.greenDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onToggleOnline,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            if (provider.isOnline) colors.recapLabel else colors.greenPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("toggle_online_button_${provider.id}")
                    ) {
                        Text(
                            text = if (provider.isOnline) {
                                stringResource(R.string.apercu_toggle_online)
                            } else {
                                stringResource(R.string.apercu_toggle_offline)
                            },
                            maxLines = 1,
                            softWrap = false,
                            color = if (provider.isOnline) colors.inkBlack else colors.greenPrimary,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderDetailSheet(
    provider: ServiceProvider,
    isMine: Boolean,
    existingConversation: Conversation?,
    initialExpandComposer: Boolean,
    isSendingMessage: Boolean,
    onDismiss: () -> Unit,
    onToggleOnline: () -> Unit,
    onOpenExistingChat: (String) -> Unit,
    onSendServiceRequest: (String) -> Unit,
    onOpenPhotoPreview: (Int, Int) -> Unit,
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onCallOwner: () -> Unit = {},
    onOpenWhatsapp: () -> Unit = {},
    onUpdateDescriptions: ((presentation: String, opportunite: String, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onBoostFeedback: (String) -> Unit = {},
    onOpenBoostForm: ((PublicationBoostPayload, BoostAdPlatform) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRequestField by remember(provider.id, initialExpandComposer) {
        mutableStateOf(initialExpandComposer && provider.isOnline && !isMine)
    }
    var requestText by remember(provider.id) { mutableStateOf("") }
    var showEditDescriptionDialog by remember(provider.id) { mutableStateOf(false) }
    var showBoostDialog by remember(provider.id) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.pureWhite
    ) {
        val categoryLabel = provider.domaine.ifBlank { provider.metier }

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
                    testTag = "boost_publication_button_provider_${provider.id}"
                )
            }

            if (provider.photoDataList.isNotEmpty()) {
                PublicationDetailPhotoCarousel(
                    photos = provider.photoDataList,
                    contentDescription = provider.nom,
                    categoryBadgeLabel = categoryLabel,
                    onOpenPhotoPreview = onOpenPhotoPreview,
                    photoHeight = 220.dp,
                    photoTestTagPrefix = "detail_photo_${provider.id}",
                    topRightBadge = {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (provider.isOnline) colors.greenPrimary else colors.offlineBadgeBg,
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = if (provider.isOnline) {
                                    stringResource(R.string.apercu_online_label)
                                } else {
                                    stringResource(R.string.apercu_offline_label)
                                },
                                color = colors.pureWhite,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (provider.associatedPartnerId.isNotBlank() && provider.associatedPartnerName.isNotBlank()) {
                AssociatedPartnerRow(
                    partnerId = provider.associatedPartnerId,
                    partnerName = provider.associatedPartnerName,
                    partnerLogoBase64 = provider.associatedPartnerLogo,
                    publicPartners = publicPartners,
                    onOpenPartner = { partnerId ->
                        onDismiss()
                        onOpenPartner(partnerId)
                    },
                    testTagPrefix = "provider_detail_${provider.id}"
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (provider.photoDataList.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    PublicationCategoryBadgePill(label = categoryLabel)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (provider.isOnline) colors.greenPrimary else colors.offlineBadgeBg
                    ) {
                        Text(
                            text = if (provider.isOnline) {
                                stringResource(R.string.apercu_online_label)
                            } else {
                                stringResource(R.string.apercu_offline_label)
                            },
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            PublicationDetailHeaderBlock(
                title = provider.nom,
                highlightSubtitle = provider.metier.ifBlank { provider.domaine },
                trailingHeaderAction = if (isMine && onUpdateDescriptions != null) {
                    {
                        EditDescriptionSmallIconButton(
                            onClick = { showEditDescriptionDialog = true },
                            testTag = "provider_detail_edit_description_button"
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
                if (provider.ville.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.LocationOn,
                        iconTint = colors.locationPinRed,
                        label = stringResource(R.string.detail_label_location),
                        value = provider.ville
                    )
                }
                if (provider.domaine.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.WorkOutline,
                        iconTint = colors.boutiqueBlue,
                        label = stringResource(R.string.recap_domaine),
                        value = provider.domaine
                    )
                }
                if (provider.experience.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.WorkspacePremium,
                        iconTint = colors.brandOrange,
                        label = stringResource(R.string.apercu_detail_experience),
                        value = provider.experience
                    )
                }
                if (provider.dispo.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.Schedule,
                        iconTint = colors.greenPrimary,
                        label = stringResource(R.string.apercu_detail_dispo),
                        value = provider.dispo
                    )
                }
                if (provider.zone.isNotBlank()) {
                    PublicationDetailIconRow(
                        icon = Icons.Rounded.TravelExplore,
                        iconTint = colors.boutiqueBlue,
                        label = stringResource(R.string.apercu_detail_zone),
                        value = provider.zone
                    )
                }
                if (provider.presentation.isNotBlank()) {
                    PublicationDetailIconSection(
                        icon = Icons.Rounded.Description,
                        iconTint = colors.boutiqueBlue,
                        title = stringResource(R.string.detail_label_desc_presentation),
                        body = provider.presentation
                    )
                }
                if (provider.opportunite.isNotBlank()) {
                    PublicationDetailIconSection(
                        icon = Icons.Rounded.Star,
                        iconTint = colors.brandOrange,
                        title = stringResource(R.string.apercu_detail_opportunite),
                        body = provider.opportunite
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            PublicationContactIconsRow(
                showMessage = !isMine && provider.isOnline,
                onMessageClick = {
                    if (existingConversation != null) {
                        onOpenExistingChat(existingConversation.id)
                    } else {
                        showRequestField = !showRequestField
                    }
                },
                showCallAndWhatsapp = provider.showWhatsapp,
                onCallClick = onCallOwner,
                onWhatsappClick = onOpenWhatsapp,
                websiteUrl = provider.socialLink,
                locationUrl = provider.locationLink,
                onOpenUrl = onOpenExternalUrl,
                messageTestTag = "request_service_button",
                callTestTag = "provider_detail_call_button",
                whatsappTestTag = "provider_detail_whatsapp_button",
                websiteTestTag = "provider_detail_${provider.id}_social_link_button",
                locationTestTag = "provider_detail_${provider.id}_location_link_button"
            )

            if (isMine) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onToggleOnline,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (provider.isOnline) colors.inkBlack else colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = if (provider.isOnline) {
                            stringResource(R.string.apercu_toggle_online)
                        } else {
                            stringResource(R.string.apercu_toggle_offline)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (!provider.isOnline) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.searchBarBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.apercu_offline_notice),
                        color = colors.cardSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (showRequestField) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.msg_request_title, provider.nom),
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = requestText,
                    onValueChange = { requestText = it },
                    placeholder = {
                        Text(stringResource(R.string.msg_request_placeholder))
                    },
                    trailingIcon = {
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.msg_request_placeholder),
                            testTag = "service_request_input_audio_icon"
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        autoCorrectEnabled = true
                    ),
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.greenPrimary,
                        unfocusedBorderColor = colors.chatInputBorder,
                        focusedTextColor = colors.inkBlack,
                        unfocusedTextColor = colors.inkBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_request_input")
                )
                FrenchCorrectionSuggestionBar(
                    text = requestText,
                    onApplyText = { requestText = it },
                    testTagPrefix = "service_request"
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onSendServiceRequest(requestText) },
                    enabled = requestText.trim().isNotEmpty() && !isSendingMessage,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("send_service_request_button")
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }

    if (showEditDescriptionDialog && onUpdateDescriptions != null) {
        val presLabel = stringResource(R.string.detail_label_desc_presentation)
        val oppLabel = stringResource(R.string.apercu_detail_opportunite)
        EditPublicationDescriptionDialog(
            publicationTitle = provider.nom,
            fields = listOf(
                EditableDescriptionField(
                    key = "presentation",
                    label = "$presLabel *",
                    initialValue = provider.presentation,
                    minLength = 2,
                    maxLength = 1500,
                    minLines = 4
                ),
                EditableDescriptionField(
                    key = "opportunite",
                    label = oppLabel,
                    initialValue = provider.opportunite,
                    minLength = 0,
                    maxLength = 1000,
                    minLines = 3
                )
            ),
            onDismiss = { showEditDescriptionDialog = false },
            onSave = { values, onDone ->
                onUpdateDescriptions(
                    values["presentation"].orEmpty(),
                    values["opportunite"].orEmpty(),
                    onDone
                )
            }
        )
    }

    if (showBoostDialog) {
        val payload = provider.toBoostPayload()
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

@Composable
fun DeleteProviderConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRelationColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.pureWhite,
        titleContentColor = colors.inkBlack,
        textContentColor = colors.inkBlack,
        title = {
            Text(
                text = stringResource(R.string.apercu_delete_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Text(
                text = stringResource(R.string.apercu_delete_message),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorBorder,
                    contentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_delete_provider_button")
            ) {
                Text(
                    text = stringResource(R.string.apercu_delete_confirm),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("cancel_delete_provider_button")
            ) {
                Text(
                    text = stringResource(R.string.apercu_delete_cancel),
                    color = colors.inkBlack,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier.testTag("delete_provider_dialog")
    )
}
