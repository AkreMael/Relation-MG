package com.example.ui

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.ImageCompressionHelper
import com.example.data.IvorianCityCatalog
import com.example.data.ModerationStatus
import com.example.data.PartnerActivityType
import com.example.data.PartnerPrivateProfile
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerSpace
import com.example.data.PartnershipFormConfig
import com.example.data.PartnershipFormFieldSpec
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipRequest
import com.example.data.PartnershipRequestStatus
import com.example.ui.components.BackPillButton
import com.example.ui.components.CitySuggestionsPanel
import com.example.ui.components.FrenchCorrectionSuggestionBar
import com.example.ui.components.ModerationStatusBadge
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.ResubmitBanner
import com.example.ui.components.appWhiteOutlinedTextFieldColors
import com.example.ui.theme.LocalRelationColors

@Composable
fun PartnershipWelcomeScreen(
    selectedActivityType: PartnerActivityType,
    myRequests: List<PartnershipRequest>,
    mySpaces: List<PartnerSpace>,
    onSelectActivityType: (PartnerActivityType) -> Unit,
    onNextClick: () -> Unit,
    onOpenMyPartnerSpace: () -> Unit,
    onOpenPartnersDirectory: () -> Unit,
    onBack: () -> Unit,
    myPrivateProfiles: List<PartnerPrivateProfile> = emptyList(),
    myPublicProfiles: List<PartnerPublicProfile> = emptyList(),
    createdPartnershipsCount: Int = myRequests.size,
    isCreationLimitReached: Boolean = createdPartnershipsCount >= PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER.toInt(),
    onActivatePartnerSpace: (
        PartnershipRequest,
        PartnerPrivateProfile?,
        PartnerPublicProfile?,
        PartnerSpace?
    ) -> Unit = { _, _, _, _ -> },
    onResubmitRefusedRequest: (
        PartnershipRequest,
        PartnerPrivateProfile?,
        PartnerPublicProfile?,
        PartnerSpace?
    ) -> Unit = { _, _, _, _ -> },
    onDeleteRefusedRequest: (partnerId: String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val hasActiveSpace = mySpaces.any { it.spaceEnabled } || myPublicProfiles.any { it.spaceEnabled }
    var requestPendingDelete by remember { mutableStateOf<PartnershipRequest?>(null) }
    var myRequestsSectionOffsetY by remember { mutableIntStateOf(0) }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.36f,
        bottomBackdropOverlayBottomAlpha = 0.14f,
        bottomBackdropHeightFraction = 0.45f,
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BackPillButton(onClick = onBack)
                    OutlinedButton(
                        onClick = onOpenPartnersDirectory,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, colors.pureWhite),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.pureWhite.copy(alpha = 0.18f),
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Voir les partenaires",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.pureWhite,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.brandOrange.copy(alpha = 0.14f),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Handshake,
                                        contentDescription = null,
                                        tint = colors.brandOrange,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.partnership_welcome_title),
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp,
                                    lineHeight = 24.sp
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("partnership_welcome_title")
                            )
                        }

                        Text(
                            text = stringResource(R.string.partnership_welcome_intro),
                            color = colors.cardSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp
                            )
                        )

                        HorizontalDivider(color = colors.recapDivider)

                        if (isCreationLimitReached) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.pendingAmberBg,
                                border = BorderStroke(1.5.dp, colors.brandOrange),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partnership_limit_reached_card")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = colors.brandOrangeOuter,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.partnership_limit_reached_message),
                                            color = colors.inkBlack,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            lineHeight = 20.sp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("partnership_limit_reached_message")
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.partnership_limit_reached_desc),
                                        color = colors.cardSubtitle,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                val targetY = myRequestsSectionOffsetY.coerceAtLeast(0)
                                                scrollState.animateScrollTo(targetY)
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.brandOrange,
                                            contentColor = colors.pureWhite
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("partnership_limit_view_mine_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.partnership_limit_view_mine_cta),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.partnership_choose_type_label),
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp
                                )
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PartnerActivityType.entries.forEach { type ->
                                    val isSelected = type == selectedActivityType
                                    Surface(
                                        onClick = { onSelectActivityType(type) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) colors.brandOrange.copy(alpha = 0.1f) else colors.pureWhite,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) colors.brandOrange else colors.recapDivider
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("partnership_type_option_${type.firestoreValue}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { onSelectActivityType(type) },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = colors.brandOrange
                                                )
                                            )
                                            Icon(
                                                imageVector = activityTypeIcon(type),
                                                contentDescription = null,
                                                tint = if (isSelected) colors.brandOrange else colors.cardSubtitle,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = type.title,
                                                color = colors.inkBlack,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 14.sp,
                                                    lineHeight = 19.sp
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = onNextClick,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.greenPrimary,
                                    contentColor = colors.pureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("partnership_welcome_next_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.partnership_next_cta),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }

                if (hasActiveSpace || myRequests.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.pureWhite,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                myRequestsSectionOffsetY = coords.positionInParent().y.toInt()
                            }
                            .testTag("partnership_my_requests_section")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Text(
                                text = "Mes demandes & Mon espace",
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            if (hasActiveSpace) {
                                Button(
                                    onClick = onOpenMyPartnerSpace,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.boutiqueBlue,
                                        contentColor = colors.pureWhite
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("partnership_open_my_space_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.profile_btn_my_partner_space),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            myRequests.forEach { req ->
                                val statusEnum = PartnershipRequestStatus.fromFirestore(req.status)
                                val modStatus = when (statusEnum) {
                                    PartnershipRequestStatus.ACCEPTEE -> ModerationStatus.ACCEPTEE
                                    PartnershipRequestStatus.REFUSEE -> ModerationStatus.REFUSEE
                                    PartnershipRequestStatus.EN_ATTENTE -> ModerationStatus.EN_ATTENTE_VALIDATION
                                }
                                val matchingSpace = mySpaces.firstOrNull { it.partnerId == req.partnerId }
                                val matchingPriv = myPrivateProfiles.firstOrNull { it.partnerId == req.partnerId }
                                val matchingPub = myPublicProfiles.firstOrNull { it.partnerId == req.partnerId }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.searchBarBg.copy(alpha = 0.5f),
                                    border = if (statusEnum == PartnershipRequestStatus.REFUSEE) {
                                        BorderStroke(1.2.dp, colors.errorBorder)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("partnership_my_request_${req.partnerId}")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = req.companyName,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkBlack,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            ModerationStatusBadge(status = modStatus)
                                            IconButton(
                                                onClick = { requestPendingDelete = req },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("partnership_delete_request_${req.partnerId}")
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
                                            text = "${PartnerActivityType.fromFirestore(req.activityType).shortLabel} · ${req.city}",
                                            color = colors.cardSubtitle,
                                            fontSize = 12.5.sp
                                        )
                                        if (req.spaceRequested) {
                                            Text(
                                                text = if (matchingSpace?.spaceEnabled == true) {
                                                    "Mon Espace activé"
                                                } else {
                                                    "Option Mon Espace : ${matchingSpace?.activationPaymentStatus ?: "En attente"}"
                                                },
                                                color = colors.boutiqueBlue,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (statusEnum == PartnershipRequestStatus.REFUSEE) {
                                            val displayedReason = req.rejectionReason
                                            val displayedMsg = req.rejectionMessage.ifBlank { req.adminNote }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.refusalRedBg,
                                                border = BorderStroke(1.dp, colors.errorBorder.copy(alpha = 0.4f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(10.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.user_refusal_title),
                                                        color = colors.errorText,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.5.sp
                                                    )
                                                    if (displayedReason.isNotBlank()) {
                                                        Text(
                                                            text = stringResource(R.string.user_refusal_reason_prefix, displayedReason),
                                                            color = colors.inkBlack,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                    if (displayedMsg.isNotBlank()) {
                                                        Text(
                                                            text = stringResource(R.string.user_refusal_message_prefix, displayedMsg),
                                                            color = colors.inkBlack,
                                                            fontSize = 12.sp,
                                                            lineHeight = 17.sp
                                                        )
                                                    }
                                                }
                                            }
                                            Button(
                                                onClick = {
                                                    onResubmitRefusedRequest(
                                                        req,
                                                        matchingPriv,
                                                        matchingPub,
                                                        matchingSpace
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.brandOrange,
                                                    contentColor = colors.pureWhite
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("partnership_retry_request_${req.partnerId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.user_refusal_retry_cta),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            if (statusEnum == PartnershipRequestStatus.EN_ATTENTE) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = colors.pendingAmberBg,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.user_pending_validation_desc),
                                                        color = colors.pendingAmberText,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        modifier = Modifier.padding(8.dp)
                                                    )
                                                }
                                            }
                                            if (req.adminNote.isNotBlank()) {
                                                Text(
                                                    text = "Note admin : ${req.adminNote}",
                                                    color = colors.inkBlack,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                        val spaceAlreadyEnabled = matchingSpace?.spaceEnabled == true ||
                                            matchingPub?.spaceEnabled == true
                                        val canActivateSpace = statusEnum != PartnershipRequestStatus.REFUSEE &&
                                            !req.spaceRequested &&
                                            !spaceAlreadyEnabled
                                        if (canActivateSpace) {
                                            Button(
                                                onClick = {
                                                    onActivatePartnerSpace(
                                                        req,
                                                        matchingPriv,
                                                        matchingPub,
                                                        matchingSpace
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.greenPrimary,
                                                    contentColor = colors.pureWhite
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("partnership_activate_space_${req.partnerId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Storefront,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.partnership_activate_space_btn),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 13.sp
                                                )
                                            }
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

    requestPendingDelete?.let { target ->
        val isRefused = PartnershipRequestStatus.fromFirestore(target.status) == PartnershipRequestStatus.REFUSEE
        AlertDialog(
            onDismissRequest = { requestPendingDelete = null },
            containerColor = colors.pureWhite,
            title = {
                Text(
                    text = stringResource(
                        if (isRefused) {
                            R.string.refused_delete_dialog_title
                        } else {
                            R.string.partner_dossier_delete_title
                        }
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBlack
                )
            },
            text = {
                Text(
                    text = if (isRefused) {
                        stringResource(R.string.refused_delete_dialog_message)
                    } else {
                        stringResource(R.string.partner_dossier_delete_message, target.companyName)
                    },
                    color = colors.cardSubtitle,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        requestPendingDelete = null
                        onDeleteRefusedRequest(target.partnerId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorBorder,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("partnership_delete_confirm_button")
                ) {
                    Text(stringResource(R.string.refused_delete_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { requestPendingDelete = null },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("partnership_delete_cancel_button")
                ) {
                    Text(stringResource(R.string.apercu_delete_cancel), color = colors.inkBlack)
                }
            },
            modifier = Modifier.testTag("partnership_delete_confirm_dialog")
        )
    }
}

@Composable
fun PartnershipFormScreen(
    uiState: PartnershipUiState,
    formConfig: PartnershipFormConfig,
    onBack: () -> Unit,
    onFieldChange: (String, String) -> Unit,
    onAllowPublicGmailChange: (Boolean) -> Unit,
    onPickLogoClick: () -> Unit,
    onClearLogoClick: () -> Unit,
    onSpaceRequestedChange: (Boolean) -> Unit,
    onSubmitClick: () -> Unit,
    isCreationLimitReached: Boolean = false,
    onViewMyPartnershipsClick: () -> Unit = onBack
) {
    val colors = LocalRelationColors.current
    val scrollState = rememberScrollState()
    val logoBitmap = remember(uiState.logoBase64) {
        if (uiState.logoBase64.isBlank()) null
        else ImageCompressionHelper.decodeBase64ToBitmap(uiState.logoBase64)
    }
    val listingFee = PartnershipFormConfig.DEFAULT_PARTNER_LISTING_FEE_CFA
    val spaceAddOnFee = formConfig.spaceActivationFeeCfa.coerceAtLeast(
        PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA
    )
    val withSpaceTotalFee = listingFee + spaceAddOnFee
    val isLateSpaceActivation = uiState.activatingSpaceForPartnerId != null
    val isFormBlockedByLimit = isCreationLimitReached &&
        uiState.editingRejectedPartnerId == null &&
        !isLateSpaceActivation
    val selectedTierFee = when {
        isLateSpaceActivation -> spaceAddOnFee
        uiState.spaceRequested -> withSpaceTotalFee
        else -> listingFee
    }
    val alreadyPaid = !isLateSpaceActivation &&
        uiState.existingActivationPaymentStatus == PartnershipPaymentStatus.CONFIRME.firestoreValue &&
        uiState.existingActivationFeeCfa >= selectedTierFee
    val totalToPay = if (alreadyPaid) 0L else selectedTierFee

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.36f,
        bottomBackdropOverlayBottomAlpha = 0.14f,
        bottomBackdropHeightFraction = 0.45f,
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {
                BackPillButton(onClick = onBack)

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.pureWhite,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isFormBlockedByLimit) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .padding(20.dp)
                                .testTag("partnership_form_limit_blocked_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = colors.brandOrangeOuter,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = stringResource(R.string.partnership_limit_reached_message),
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("partnership_limit_reached_message")
                                )
                            }
                            Text(
                                text = stringResource(R.string.partnership_limit_reached_desc),
                                color = colors.cardSubtitle,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                            Button(
                                onClick = onViewMyPartnershipsClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.brandOrange,
                                    contentColor = colors.pureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("partnership_limit_view_mine_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.partnership_limit_view_mine_cta),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp
                                )
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = if (isLateSpaceActivation) {
                                    stringResource(R.string.partnership_late_space_title)
                                } else {
                                    stringResource(R.string.partnership_form_title)
                                },
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp
                                )
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.boutiqueBlue.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    text = "Activité choisie : ${uiState.selectedActivityType.shortLabel}",
                                    color = colors.boutiqueBlue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }

                            if (uiState.editingRejectedPartnerId != null) {
                                ResubmitBanner()
                            }

                        // Dynamic Admin-Configurable Fields
                        formConfig.fields.sortedBy { it.sortOrder }.forEach { spec ->
                            DynamicPartnershipFieldInput(
                                spec = spec,
                                value = uiState.formFieldValues[spec.id].orEmpty(),
                                isInvalid = spec.id in uiState.invalidFormFieldIds,
                                onValueChange = { onFieldChange(spec.id, it) }
                            )
                        }

                        // Public Gmail consent toggle
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.searchBarBg.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, colors.recapDivider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAllowPublicGmailChange(!uiState.allowPublicGmail) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Checkbox(
                                    checked = uiState.allowPublicGmail,
                                    onCheckedChange = onAllowPublicGmailChange,
                                    colors = CheckboxDefaults.colors(checkedColor = colors.greenPrimary),
                                    modifier = Modifier.testTag("partnership_public_gmail_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.partnership_gmail_public_toggle),
                                            color = colors.inkBlack,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        com.example.ui.components.SmallWhiteAudioIcon(
                                            spokenText = stringResource(R.string.partnership_gmail_public_toggle),
                                            testTag = "partnership_audio_public_gmail"
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.partnership_gmail_private_note),
                                        color = colors.cardSubtitle,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }

                        // Optional Logo / Official Photo
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.partnership_logo_label),
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                com.example.ui.components.SmallWhiteAudioIcon(
                                    spokenText = stringResource(R.string.partnership_logo_label),
                                    testTag = "partnership_audio_logo"
                                )
                            }
                            if (logoBitmap != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Image(
                                        bitmap = logoBitmap.asImageBitmap(),
                                        contentDescription = "Logo sélectionné",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(
                                            onClick = onPickLogoClick,
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(stringResource(R.string.partnership_logo_change))
                                        }
                                        TextButton(onClick = onClearLogoClick) {
                                            Text(
                                                text = stringResource(R.string.partnership_logo_remove),
                                                color = colors.errorBorder
                                            )
                                        }
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onPickLogoClick,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.5.dp, colors.brandOrange),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("partnership_pick_logo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = colors.brandOrange
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.partnership_logo_pick),
                                        color = colors.inkBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.recapDivider)

                        // Formula selection: Simple listing (290 F) vs Listing + Partner Space (1290 F),
                        // or dedicated space activation checkbox when upgrading an existing partnership.
                        Text(
                            text = if (isLateSpaceActivation) {
                                stringResource(R.string.partnership_late_space_title)
                            } else {
                                stringResource(R.string.partnership_fee_mode_title)
                            },
                            color = colors.inkBlack,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )

                        if (isLateSpaceActivation) {
                            Surface(
                                onClick = { onSpaceRequestedChange(!uiState.spaceRequested) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (uiState.spaceRequested) {
                                    colors.greenPrimary.copy(alpha = 0.1f)
                                } else {
                                    colors.searchBarBg.copy(alpha = 0.38f)
                                },
                                border = BorderStroke(
                                    width = if (uiState.spaceRequested) 2.dp else 1.dp,
                                    color = if (uiState.spaceRequested) colors.greenPrimary else colors.recapDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partnership_activate_space_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Checkbox(
                                        checked = uiState.spaceRequested,
                                        onCheckedChange = onSpaceRequestedChange,
                                        colors = CheckboxDefaults.colors(checkedColor = colors.greenPrimary),
                                        modifier = Modifier.testTag("partnership_activate_space_checkbox")
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.partnership_late_space_checkbox,
                                                    spaceAddOnFee
                                                ),
                                                color = colors.inkBlack,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = if (uiState.spaceRequested) colors.greenPrimary else colors.brandOrange
                                            ) {
                                                Text(
                                                    text = "$spaceAddOnFee F CFA",
                                                    color = colors.pureWhite,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.partnership_late_space_checkbox_desc,
                                                spaceAddOnFee
                                            ),
                                            color = colors.cardSubtitle,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = { onSpaceRequestedChange(false) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (!uiState.spaceRequested) {
                                    colors.boutiqueBlue.copy(alpha = 0.09f)
                                } else {
                                    colors.searchBarBg.copy(alpha = 0.38f)
                                },
                                border = BorderStroke(
                                    width = if (!uiState.spaceRequested) 2.dp else 1.dp,
                                    color = if (!uiState.spaceRequested) colors.boutiqueBlue else colors.recapDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partnership_option_simple_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    RadioButton(
                                        selected = !uiState.spaceRequested,
                                        onClick = { onSpaceRequestedChange(false) },
                                        colors = RadioButtonDefaults.colors(selectedColor = colors.boutiqueBlue),
                                        modifier = Modifier.testTag("partnership_option_simple_radio")
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = stringResource(R.string.partnership_option_simple_title),
                                                color = colors.inkBlack,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = if (!uiState.spaceRequested) colors.boutiqueBlue else colors.brandOrange
                                            ) {
                                                Text(
                                                    text = "$listingFee F CFA",
                                                    color = colors.pureWhite,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.partnership_option_simple_desc, listingFee),
                                            color = colors.cardSubtitle,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { onSpaceRequestedChange(true) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (uiState.spaceRequested) {
                                    colors.greenPrimary.copy(alpha = 0.1f)
                                } else {
                                    colors.searchBarBg.copy(alpha = 0.38f)
                                },
                                border = BorderStroke(
                                    width = if (uiState.spaceRequested) 2.dp else 1.dp,
                                    color = if (uiState.spaceRequested) colors.greenPrimary else colors.recapDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partnership_activate_space_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    RadioButton(
                                        selected = uiState.spaceRequested,
                                        onClick = { onSpaceRequestedChange(true) },
                                        colors = RadioButtonDefaults.colors(selectedColor = colors.greenPrimary),
                                        modifier = Modifier.testTag("partnership_activate_space_checkbox")
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = stringResource(R.string.partnership_activate_space_checkbox),
                                                color = colors.inkBlack,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = if (uiState.spaceRequested) colors.greenPrimary else colors.brandOrange
                                            ) {
                                                Text(
                                                    text = "$withSpaceTotalFee F CFA",
                                                    color = colors.pureWhite,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.partnership_activate_space_desc,
                                                listingFee,
                                                spaceAddOnFee
                                            ),
                                            color = colors.cardSubtitle,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Live Fee Breakdown Summary
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.amountBoxBlack,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.partnership_total_fee_label),
                                    color = colors.pureWhite.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                )
                                Text(
                                    text = "$totalToPay F CFA",
                                    color = colors.brandOrange,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    modifier = Modifier.testTag("partnership_total_fee_value")
                                )
                            }
                        }

                        Button(
                            onClick = onSubmitClick,
                            enabled = !uiState.isSubmittingApplication,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.spaceRequested) colors.greenPrimary else colors.boutiqueBlue,
                                contentColor = colors.pureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("partnership_form_submit_button")
                        ) {
                            if (uiState.isSubmittingApplication) {
                                CircularProgressIndicator(
                                    color = colors.pureWhite,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = when {
                                    totalToPay > 0L -> stringResource(R.string.partnership_submit_paid_cta, totalToPay)
                                    uiState.editingRejectedPartnerId != null -> stringResource(R.string.user_refusal_retry_cta)
                                    else -> stringResource(R.string.partnership_submit_free_cta)
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            )
                        }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun DynamicPartnershipFieldInput(
    spec: PartnershipFormFieldSpec,
    value: String,
    isInvalid: Boolean,
    onValueChange: (String) -> Unit
) {
    val colors = LocalRelationColors.current
    val focusManager = LocalFocusManager.current
    val isMultiline = spec.fieldType == "MULTILINE"
    val isCityField = remember(spec.id, spec.systemKey, spec.label) {
        IvorianCityCatalog.isCityFieldSpec(spec.id, spec.systemKey, spec.label)
    }
    val enableFrenchCorrection = (spec.fieldType == "TEXT" || spec.fieldType == "MULTILINE") &&
        !isCityField &&
        spec.systemKey != DefaultPartnershipFormSchemas.KEY_MANAGER_NAME
    var isFocused by remember { mutableStateOf(false) }
    var lastSelectedCity by remember(spec.id) { mutableStateOf<String?>(null) }

    val keyboardType = when (spec.fieldType) {
        "PHONE" -> KeyboardType.Phone
        "EMAIL" -> KeyboardType.Email
        "URL" -> KeyboardType.Uri
        else -> KeyboardType.Text
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = buildString {
                    append(spec.label)
                    if (spec.requiredField) append(" *")
                },
                color = colors.inkBlack,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                modifier = Modifier.weight(1f, fill = false)
            )
            com.example.ui.components.SmallWhiteAudioIcon(
                spokenText = spec.label,
                testTag = "partnership_audio_${spec.id}"
            )
            Spacer(modifier = Modifier.weight(1f))
            if (spec.privateField || spec.id == DefaultPartnershipFormSchemas.KEY_GMAIL) {
                Surface(
                    shape = CircleShape,
                    color = colors.recapDivider
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.cardSubtitle,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = if (spec.privateField) "Privé" else "Selon choix",
                            color = colors.cardSubtitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = { updated ->
                if (isCityField && updated != lastSelectedCity) {
                    lastSelectedCity = null
                }
                onValueChange(updated)
            },
            placeholder = if (spec.placeholder.isNotBlank()) {
                { Text(spec.placeholder, color = colors.fieldPlaceholder, fontSize = 13.5.sp) }
            } else null,
            isError = isInvalid,
            singleLine = !isMultiline,
            minLines = if (isMultiline) 3 else 1,
            maxLines = if (isMultiline) 6 else 1,
            textStyle = TextStyle(
                color = colors.inkBlack,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = when {
                    spec.fieldType == "EMAIL" || spec.fieldType == "URL" -> KeyboardCapitalization.None
                    isCityField -> KeyboardCapitalization.Words
                    else -> KeyboardCapitalization.Sentences
                },
                autoCorrectEnabled = when {
                    enableFrenchCorrection -> true
                    isCityField -> false
                    else -> null
                },
                keyboardType = keyboardType
            ),
            colors = appWhiteOutlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (isMultiline) 96.dp else 48.dp)
                .onFocusChanged { isFocused = it.isFocused }
                .testTag("partnership_input_${spec.id}")
        )
        if (isCityField) {
            CitySuggestionsPanel(
                query = value,
                isVisible = isFocused && value.trim().isNotEmpty() && lastSelectedCity != value,
                onSelectCity = { selectedCity ->
                    lastSelectedCity = selectedCity
                    onValueChange(selectedCity)
                    focusManager.clearFocus()
                },
                onDismiss = {
                    lastSelectedCity = value
                },
                testTagPrefix = "partnership_${spec.id}"
            )
        }
        if (enableFrenchCorrection) {
            FrenchCorrectionSuggestionBar(
                text = value,
                onApplyText = onValueChange,
                testTagPrefix = "partnership_${spec.id}"
            )
        }
        if (isInvalid) {
            Text(
                text = "Ce champ est obligatoire.",
                color = colors.errorBorder,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun activityTypeIcon(type: PartnerActivityType): ImageVector {
    return when (type) {
        PartnerActivityType.ENTREPRISE -> Icons.Rounded.Business
        PartnerActivityType.AGENCE_IMMOBILIERE -> Icons.Rounded.Apartment
        PartnerActivityType.AGENCE_AUTOMOBILE -> Icons.Rounded.DirectionsCar
        PartnerActivityType.AUTRE -> Icons.Rounded.WorkOutline
    }
}
