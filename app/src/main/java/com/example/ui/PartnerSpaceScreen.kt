package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WorkOutline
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ImageCompressionHelper
import com.example.data.ModerationStatus
import com.example.data.OwnedPartnerSpaceEntry
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnershipFormConfig
import com.example.data.PartnershipPayment
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipPaymentType
import com.example.data.formatAmountWithCfa
import com.example.data.isExpired
import com.example.data.rememberCurrentEpochMs
import com.example.ui.components.BackPillButton
import com.example.ui.components.CfaAmountVisualTransformation
import com.example.ui.components.CitySuggestionsPanel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ExpiredPublicationDeleteConfirmationDialog
import com.example.ui.components.FrenchCorrectionSuggestionBar
import com.example.ui.components.ModerationStatusBadge
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.PublicationExpiredOwnerOverlay
import com.example.ui.components.ResubmitBanner
import com.example.ui.components.appWhiteOutlinedTextFieldColors
import com.example.ui.theme.LocalRelationColors

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.example.ui.components.SmallWhiteAudioIcon

@Composable
fun PartnerSpaceScreen(
    partner: PartnerPublicProfile?,
    partnerSpace: PartnerSpace?,
    uiState: PartnershipUiState,
    myPublications: List<PartnerPublication>,
    myPayments: List<PartnershipPayment>,
    onBack: () -> Unit,
    onCategoryChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onHasPriceChange: (Boolean) -> Unit,
    onPriceChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onExtraDetailChange: (String, String) -> Unit,
    onLocationLinkChange: (String) -> Unit = {},
    onSocialLinkChange: (String) -> Unit = {},
    onPickPhotosClick: () -> Unit,
    onRemoveNewPhoto: (Int) -> Unit,
    onRemoveExistingPhoto: (Int) -> Unit,
    onSubmitOrEditClick: (PartnerPublicProfile, onSaved: () -> Unit) -> Unit,
    onCancelEditClick: (PartnerPublicProfile) -> Unit,
    onEditPublication: (PartnerPublication) -> Unit,
    onDeletePublication: (String) -> Unit,
    onResumePendingPayment: (PartnerPublication) -> Unit,
    onResubmitRejectedPublication: (PartnerPublication) -> Unit = {},
    onIncludeWhatsappChange: (Boolean) -> Unit = {},
    formConfigs: Map<PartnerActivityType, PartnershipFormConfig> = emptyMap(),
    accountPhoneNumber: String = "",
    activatedSpaces: List<OwnedPartnerSpaceEntry> = emptyList(),
    onSelectSpace: (PartnerPublicProfile) -> Unit = {},
    onChangeSelectedSpace: () -> Unit = {},
    onDeletePayment: (String) -> Unit = {},
    onDeletePartnerSpace: (partnerId: String, onDeleted: () -> Unit) -> Unit = { _, _ -> },
    openPublishTabNonce: Int = 0
) {
    val colors = LocalRelationColors.current
    var selectedTab by remember(partner?.partnerId) { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(openPublishTabNonce) {
        if (openPublishTabNonce > 0) {
            selectedTab = 0
        }
    }
    var pubPendingDelete by remember { mutableStateOf<PartnerPublication?>(null) }
    var paymentPendingDelete by remember { mutableStateOf<PartnershipPayment?>(null) }
    var spacePendingDelete by remember { mutableStateOf<Pair<String, String>?>(null) }
    val nowMs = rememberCurrentEpochMs()
    val scrollState = rememberScrollState()

    val isSpaceActive = partnerSpace?.spaceEnabled == true || partner?.spaceEnabled == true
    val showSpaceChooser = activatedSpaces.size >= 2 && (partner == null || !isSpaceActive)
    val activityEnum = PartnerActivityType.fromFirestore(
        partner?.activityType ?: partnerSpace?.activityType ?: PartnerActivityType.ENTREPRISE.firestoreValue
    )
    val displayedPublications = remember(myPublications, partner?.partnerId, activatedSpaces.size) {
        val activePartnerId = partner?.partnerId.orEmpty()
        if (activePartnerId.isBlank() || activatedSpaces.isEmpty()) {
            myPublications
        } else {
            myPublications.filter { it.partnerId.isBlank() || it.partnerId == activePartnerId }
        }
    }
    val displayedPayments = remember(myPayments, partner?.partnerId, activatedSpaces.size) {
        val activePartnerId = partner?.partnerId.orEmpty()
        if (activePartnerId.isBlank() || activatedSpaces.isEmpty()) {
            myPayments
        } else {
            myPayments.filter { it.partnerId.isBlank() || it.partnerId == activePartnerId }
        }
    }

    val suggestedCategories = remember(activityEnum) {
        when (activityEnum) {
            PartnerActivityType.AGENCE_IMMOBILIERE -> listOf(
                "Maison à vendre",
                "Maison à louer",
                "Terrain",
                "Appartement",
                "Bureau / Magasin"
            )
            PartnerActivityType.AGENCE_AUTOMOBILE -> listOf(
                "Vente véhicule",
                "Location véhicule",
                "Achat / Reprise",
                "Pièces & Entretien"
            )
            PartnerActivityType.ENTREPRISE -> listOf(
                "Service",
                "Produit",
                "Offre spéciale",
                "Équipement"
            )
            PartnerActivityType.AUTRE -> listOf(
                "Offre",
                "Prestation",
                "Produit",
                "Annonce"
            )
        }
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.34f,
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
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
            ) {
                BackPillButton(onClick = onBack)

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.pureWhite,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = colors.boutiqueBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.partner_space_title),
                            color = colors.pureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            modifier = Modifier.testTag("partner_space_title")
                        )
                        Text(
                            text = when {
                                showSpaceChooser -> stringResource(R.string.partner_space_header_choose_subtitle)
                                partner != null && isSpaceActive -> "${partner.companyName} · ${activityEnum.shortLabel}"
                                else -> partner?.companyName ?: partnerSpace?.companyName ?: "Espace personnel"
                            },
                            color = colors.pureWhite.copy(alpha = 0.9f),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("partner_space_header_subtitle")
                        )
                    }
                    val activeHeaderPartnerId = partner?.partnerId?.ifBlank {
                        partnerSpace?.partnerId.orEmpty()
                    } ?: partnerSpace?.partnerId.orEmpty()
                    val activeHeaderCompanyName = partner?.companyName?.ifBlank {
                        partnerSpace?.companyName.orEmpty()
                    } ?: partnerSpace?.companyName.orEmpty()
                    if (!showSpaceChooser && activeHeaderPartnerId.isNotBlank()) {
                        IconButton(
                            onClick = {
                                spacePendingDelete = activeHeaderPartnerId to activeHeaderCompanyName.ifBlank { "Espace partenaire" }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.pureWhite.copy(alpha = 0.16f))
                                .testTag("partner_space_header_delete_$activeHeaderPartnerId")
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

                Spacer(modifier = Modifier.height(12.dp))

                if (showSpaceChooser) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .testTag("partner_space_chooser_list")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.pureWhite,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.partner_space_chooser_title),
                                    color = colors.boutiqueBlue,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.5.sp,
                                    modifier = Modifier.testTag("partner_space_chooser_title")
                                )
                                Text(
                                    text = stringResource(R.string.partner_space_chooser_subtitle),
                                    color = colors.cardSubtitle,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }

                        activatedSpaces.forEach { entry ->
                            val entryProfile = entry.publicProfile
                            val entryActivity = PartnerActivityType.fromFirestore(entryProfile.activityType)
                            val entryLogo = remember(entryProfile.logoBase64) {
                                if (entryProfile.logoBase64.isNotBlank()) {
                                    ImageCompressionHelper.decodeBase64ToBitmap(entryProfile.logoBase64)
                                } else {
                                    null
                                }
                            }
                            val activityIcon = when (entryActivity) {
                                PartnerActivityType.ENTREPRISE -> Icons.Rounded.Business
                                PartnerActivityType.AGENCE_IMMOBILIERE -> Icons.Rounded.Apartment
                                PartnerActivityType.AGENCE_AUTOMOBILE -> Icons.Rounded.DirectionsCar
                                PartnerActivityType.AUTRE -> Icons.Rounded.WorkOutline
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.pureWhite,
                                border = BorderStroke(1.2.dp, colors.boutiqueBlue.copy(alpha = 0.28f)),
                                shadowElevation = 5.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSpace(entryProfile) }
                                    .testTag("partner_space_choice_${entry.partnerId}")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.boutiqueBlue.copy(alpha = 0.1f),
                                            modifier = Modifier.size(52.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (entryLogo != null) {
                                                    Image(
                                                        bitmap = entryLogo.asImageBitmap(),
                                                        contentDescription = entryProfile.companyName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(CircleShape)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = activityIcon,
                                                        contentDescription = entryActivity.shortLabel,
                                                        tint = colors.boutiqueBlue,
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = entryProfile.companyName.ifBlank { entryActivity.shortLabel },
                                                color = colors.inkBlack,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(entryActivity.shortLabel)
                                                    if (entryProfile.city.isNotBlank()) {
                                                        append(" · ")
                                                        append(entryProfile.city)
                                                    }
                                                },
                                                color = colors.boutiqueBlue,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                            if (entryProfile.publicPhone.isNotBlank()) {
                                                Text(
                                                    text = entryProfile.publicPhone,
                                                    color = colors.cardSubtitle,
                                                    fontSize = 12.5.sp
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                spacePendingDelete = entry.partnerId to entryProfile.companyName.ifBlank { entryActivity.shortLabel }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("partner_space_delete_choice_${entry.partnerId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(R.string.cd_delete_item),
                                                tint = colors.errorBorder,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onSelectSpace(entryProfile) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.boutiqueBlue,
                                            contentColor = colors.pureWhite
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("partner_space_select_button_${entry.partnerId}")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.partner_space_select_cta),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                } else if (partner == null || !isSpaceActive) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.pureWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = "Mon Espace en attente d'activation",
                                color = colors.brandOrange,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = "Votre option « Mon Espace » sera disponible dès que l'administrateur aura validé votre partenariat et confirmé l'activation (${partnerSpace?.activationPaymentStatus ?: "En attente"}).",
                                color = colors.cardSubtitle,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                } else {
                    if (activatedSpaces.size >= 2) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.pureWhite.copy(alpha = 0.96f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_space_active_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.partner_space_active_label),
                                        color = colors.cardSubtitle,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${partner.companyName} · ${activityEnum.shortLabel}",
                                        color = colors.inkBlack,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onChangeSelectedSpace,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("partner_space_switch_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.partner_space_change_cta),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = colors.boutiqueBlue
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.pureWhite
                    ) {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = colors.pureWhite,
                            contentColor = colors.boutiqueBlue
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = {
                                    Text(
                                        text = if (uiState.editingPublicationId != null && !uiState.isResubmittingRejectedPub) {
                                            "Modifier"
                                        } else {
                                            "Publier"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("Mes posts (${displayedPublications.size})", fontWeight = FontWeight.Bold) }
                            )
                            Tab(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                text = { Text("Paiements (${displayedPayments.size})", fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (selectedTab) {
                        0 -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.pureWhite,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .verticalScroll(scrollState)
                                        .padding(18.dp)
                                ) {
                                    if (uiState.isResubmittingRejectedPub) {
                                        ResubmitBanner(onCancelClick = { onCancelEditClick(partner) })
                                    } else if (uiState.editingPublicationId != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.boutiqueBlue.copy(alpha = 0.1f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = "Modification de votre publication",
                                                    color = colors.boutiqueBlue,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                TextButton(onClick = { onCancelEditClick(partner) }) {
                                                    Text("Annuler")
                                                }
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.brandOrange.copy(alpha = 0.12f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Tarif de publication : 150 F CFA par annonce. L'annonce devient publique après confirmation Wave et validation de l'administrateur.",
                                                color = colors.inkBlack,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Catégorie (${activityEnum.shortLabel})",
                                            color = colors.inkBlack,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        )
                                        SmallWhiteAudioIcon(
                                            spokenText = "Catégorie ${activityEnum.shortLabel}",
                                            testTag = "partner_space_audio_category"
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        suggestedCategories.forEach { cat ->
                                            val selected = uiState.pubCategoryTag == cat
                                            FilterChip(
                                                selected = selected,
                                                onClick = { onCategoryChange(cat) },
                                                label = { Text(cat) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = colors.boutiqueBlue,
                                                    selectedLabelColor = colors.pureWhite
                                                )
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = uiState.pubCategoryTag,
                                        onValueChange = onCategoryChange,
                                        label = { Text("Catégorie ou type d'offre") },
                                        trailingIcon = {
                                            SmallWhiteAudioIcon(
                                                spokenText = "Catégorie ou type d'offre",
                                                testTag = "partner_space_audio_category_input"
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            autoCorrectEnabled = true
                                        ),
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                        colors = appWhiteOutlinedTextFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("partner_space_category_input")
                                    )
                                    FrenchCorrectionSuggestionBar(
                                        text = uiState.pubCategoryTag,
                                        onApplyText = onCategoryChange,
                                        testTagPrefix = "partner_space_category"
                                    )

                                    OutlinedTextField(
                                        value = uiState.pubTitle,
                                        onValueChange = onTitleChange,
                                        label = { Text("Titre de la publication *") },
                                        trailingIcon = {
                                            SmallWhiteAudioIcon(
                                                spokenText = "Titre de la publication",
                                                testTag = "partner_space_audio_title"
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            autoCorrectEnabled = true
                                        ),
                                        isError = "title" in uiState.pubInvalidFields,
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                        colors = appWhiteOutlinedTextFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("partner_space_title_input")
                                    )
                                    FrenchCorrectionSuggestionBar(
                                        text = uiState.pubTitle,
                                        onApplyText = onTitleChange,
                                        testTagPrefix = "partner_space_title"
                                    )

                                    OutlinedTextField(
                                        value = uiState.pubDescription,
                                        onValueChange = onDescriptionChange,
                                        label = { Text("Description détaillée *") },
                                        trailingIcon = {
                                            SmallWhiteAudioIcon(
                                                spokenText = "Description détaillée",
                                                testTag = "partner_space_audio_description"
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            autoCorrectEnabled = true
                                        ),
                                        isError = "description" in uiState.pubInvalidFields,
                                        minLines = 3,
                                        maxLines = 6,
                                        textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                        colors = appWhiteOutlinedTextFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 96.dp)
                                            .testTag("partner_space_desc_input")
                                    )
                                    FrenchCorrectionSuggestionBar(
                                        text = uiState.pubDescription,
                                        onApplyText = onDescriptionChange,
                                        testTagPrefix = "partner_space_desc"
                                    )

                                    // Optional Price OR "Sans prix" toggle
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.searchBarBg.copy(alpha = 0.4f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onHasPriceChange(!uiState.pubHasPrice) }
                                            ) {
                                                Checkbox(
                                                    checked = !uiState.pubHasPrice,
                                                    onCheckedChange = { sansPrix -> onHasPriceChange(!sansPrix) },
                                                    colors = CheckboxDefaults.colors(checkedColor = colors.brandOrange),
                                                    modifier = Modifier.testTag("partner_space_no_price_checkbox")
                                                )
                                                Text(
                                                    text = stringResource(R.string.partner_space_no_price_toggle),
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.inkBlack,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                SmallWhiteAudioIcon(
                                                    spokenText = stringResource(R.string.partner_space_no_price_toggle),
                                                    testTag = "partner_space_audio_no_price"
                                                )
                                            }
                                            if (uiState.pubHasPrice) {
                                                val priceLabelText = stringResource(R.string.partner_space_price_label)
                                                OutlinedTextField(
                                                    value = uiState.pubPriceText,
                                                    onValueChange = onPriceChange,
                                                    label = { Text(priceLabelText) },
                                                    placeholder = { Text(stringResource(R.string.partner_space_price_placeholder)) },
                                                    isError = "price" in uiState.pubInvalidFields,
                                                    singleLine = true,
                                                    textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                                    colors = appWhiteOutlinedTextFieldColors(),
                                                    shape = RoundedCornerShape(12.dp),
                                                    visualTransformation = remember { CfaAmountVisualTransformation() },
                                                    trailingIcon = {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            modifier = Modifier.padding(end = 8.dp)
                                                        ) {
                                                            if (uiState.pubPriceText.isEmpty()) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    color = colors.inkBlack.copy(alpha = 0.08f)
                                                                ) {
                                                                    Text(
                                                                        text = "CFA",
                                                                        color = colors.cardSubtitle,
                                                                        fontSize = 12.sp,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                                    )
                                                                }
                                                            }
                                                            SmallWhiteAudioIcon(
                                                                spokenText = priceLabelText,
                                                                testTag = "partner_space_audio_price"
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("partner_space_price_input")
                                                )
                                            }
                                        }
                                    }

                                    // Activity-adapted extra details
                                    val focusManager = LocalFocusManager.current
                                    if (activityEnum == PartnerActivityType.AGENCE_IMMOBILIERE) {
                                        val immoLocation = uiState.pubExtraDetails["Localisation du bien"].orEmpty()
                                        var immoLocFocused by remember { mutableStateOf(false) }
                                        var immoLocLastSelectedCity by remember { mutableStateOf<String?>(null) }
                                        OutlinedTextField(
                                            value = immoLocation,
                                            onValueChange = {
                                                if (it != immoLocLastSelectedCity) immoLocLastSelectedCity = null
                                                onExtraDetailChange("Localisation du bien", it)
                                            },
                                            label = { Text("Quartier / localisation du bien") },
                                            trailingIcon = {
                                                SmallWhiteAudioIcon(spokenText = "Quartier ou localisation du bien")
                                            },
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Words,
                                                autoCorrectEnabled = true
                                            ),
                                            singleLine = true,
                                            textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                            colors = appWhiteOutlinedTextFieldColors(),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .onFocusChanged { immoLocFocused = it.isFocused }
                                                .testTag("partner_space_immo_location_input")
                                        )
                                        CitySuggestionsPanel(
                                            query = immoLocation,
                                            isVisible = immoLocFocused && immoLocation.trim().isNotEmpty() && immoLocLastSelectedCity != immoLocation,
                                            onSelectCity = { city ->
                                                immoLocLastSelectedCity = city
                                                onExtraDetailChange("Localisation du bien", city)
                                                focusManager.clearFocus()
                                            },
                                            onDismiss = { immoLocLastSelectedCity = immoLocation },
                                            testTagPrefix = "partner_space_immo_location"
                                        )
                                        FrenchCorrectionSuggestionBar(
                                            text = immoLocation,
                                            onApplyText = { onExtraDetailChange("Localisation du bien", it) },
                                            testTagPrefix = "partner_space_immo_location"
                                        )
                                        val immoSurface = uiState.pubExtraDetails["Surface / Pièces"].orEmpty()
                                        OutlinedTextField(
                                            value = immoSurface,
                                            onValueChange = { onExtraDetailChange("Surface / Pièces", it) },
                                            label = { Text("Superficie ou nombre de pièces (optionnel)") },
                                            trailingIcon = {
                                                SmallWhiteAudioIcon(spokenText = "Superficie ou nombre de pièces")
                                            },
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences,
                                                autoCorrectEnabled = true
                                            ),
                                            singleLine = true,
                                            textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                            colors = appWhiteOutlinedTextFieldColors(),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("partner_space_immo_surface_input")
                                        )
                                        FrenchCorrectionSuggestionBar(
                                            text = immoSurface,
                                            onApplyText = { onExtraDetailChange("Surface / Pièces", it) },
                                            testTagPrefix = "partner_space_immo_surface"
                                        )
                                    } else if (activityEnum == PartnerActivityType.AGENCE_AUTOMOBILE) {
                                        val autoBrand = uiState.pubExtraDetails["Marque / Modèle"].orEmpty()
                                        OutlinedTextField(
                                            value = autoBrand,
                                            onValueChange = { onExtraDetailChange("Marque / Modèle", it) },
                                            label = { Text("Marque, modèle et année") },
                                            trailingIcon = {
                                                SmallWhiteAudioIcon(spokenText = "Marque, modèle et année")
                                            },
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences,
                                                autoCorrectEnabled = true
                                            ),
                                            singleLine = true,
                                            textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                            colors = appWhiteOutlinedTextFieldColors(),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("partner_space_auto_brand_input")
                                        )
                                        FrenchCorrectionSuggestionBar(
                                            text = autoBrand,
                                            onApplyText = { onExtraDetailChange("Marque / Modèle", it) },
                                            testTagPrefix = "partner_space_auto_brand"
                                        )
                                        val autoGear = uiState.pubExtraDetails["Carburant / Boîte"].orEmpty()
                                        OutlinedTextField(
                                            value = autoGear,
                                            onValueChange = { onExtraDetailChange("Carburant / Boîte", it) },
                                            label = { Text("Carburant / Boîte de vitesses (optionnel)") },
                                            trailingIcon = {
                                                SmallWhiteAudioIcon(spokenText = "Carburant ou boîte de vitesses")
                                            },
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences,
                                                autoCorrectEnabled = true
                                            ),
                                            singleLine = true,
                                            textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                            colors = appWhiteOutlinedTextFieldColors(),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("partner_space_auto_gear_input")
                                        )
                                        FrenchCorrectionSuggestionBar(
                                            text = autoGear,
                                            onApplyText = { onExtraDetailChange("Carburant / Boîte", it) },
                                            testTagPrefix = "partner_space_auto_gear"
                                        )
                                    }

                                    val cityValue = uiState.pubCity.ifBlank { partner.city }
                                    var isCityFocused by remember { mutableStateOf(false) }
                                    var lastSelectedPartnerCity by remember { mutableStateOf<String?>(null) }
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedTextField(
                                                value = cityValue,
                                                onValueChange = { updated ->
                                                    if (updated != lastSelectedPartnerCity) {
                                                        lastSelectedPartnerCity = null
                                                    }
                                                    onCityChange(updated)
                                                },
                                                label = { Text("Ville / Zone") },
                                                trailingIcon = {
                                                    SmallWhiteAudioIcon(
                                                        spokenText = "Ville ou zone",
                                                        testTag = "partner_space_audio_city"
                                                    )
                                                },
                                                keyboardOptions = KeyboardOptions(
                                                    capitalization = KeyboardCapitalization.Words,
                                                    autoCorrectEnabled = false
                                                ),
                                                singleLine = true,
                                                textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                                colors = appWhiteOutlinedTextFieldColors(),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .onFocusChanged { isCityFocused = it.isFocused }
                                                    .testTag("partner_space_city_input")
                                            )
                                            OutlinedTextField(
                                                value = uiState.pubContactPhone.ifBlank { partner.publicPhone },
                                                onValueChange = onPhoneChange,
                                                label = { Text("Téléphone") },
                                                trailingIcon = {
                                                    SmallWhiteAudioIcon(
                                                        spokenText = "Numéro de téléphone",
                                                        testTag = "partner_space_audio_phone"
                                                    )
                                                },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                singleLine = true,
                                                textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                                colors = appWhiteOutlinedTextFieldColors(),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("partner_space_phone_input")
                                            )
                                        }
                                        CitySuggestionsPanel(
                                            query = cityValue,
                                            isVisible = isCityFocused && cityValue.trim().isNotEmpty() && lastSelectedPartnerCity != cityValue,
                                            onSelectCity = { selectedCity ->
                                                lastSelectedPartnerCity = selectedCity
                                                onCityChange(selectedCity)
                                                focusManager.clearFocus()
                                            },
                                            onDismiss = {
                                                lastSelectedPartnerCity = cityValue
                                            },
                                            testTagPrefix = "partner_space_city"
                                        )
                                    }

                                    val locationLinkLabel = "${stringResource(R.string.label_location_link)} ${stringResource(R.string.optional_field_suffix)}"
                                    OutlinedTextField(
                                        value = uiState.pubLocationLink,
                                        onValueChange = onLocationLinkChange,
                                        label = { Text(locationLinkLabel) },
                                        placeholder = { Text(stringResource(R.string.placeholder_location_link)) },
                                        trailingIcon = {
                                            SmallWhiteAudioIcon(
                                                spokenText = stringResource(R.string.label_location_link),
                                                testTag = "partner_space_audio_location_link"
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.None,
                                            keyboardType = KeyboardType.Uri
                                        ),
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                        colors = appWhiteOutlinedTextFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("partner_space_location_link_input")
                                    )

                                    val socialLinkLabel = "${stringResource(R.string.label_social_link)} ${stringResource(R.string.optional_field_suffix)}"
                                    OutlinedTextField(
                                        value = uiState.pubSocialLink,
                                        onValueChange = onSocialLinkChange,
                                        label = { Text(socialLinkLabel) },
                                        placeholder = { Text(stringResource(R.string.placeholder_social_link)) },
                                        trailingIcon = {
                                            SmallWhiteAudioIcon(
                                                spokenText = stringResource(R.string.label_social_link),
                                                testTag = "partner_space_audio_social_link"
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.None,
                                            keyboardType = KeyboardType.Uri
                                        ),
                                        singleLine = true,
                                        textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                        colors = appWhiteOutlinedTextFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("partner_space_social_link_input")
                                    )

                                    // Photos section (max 3)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Photos (max 3) *",
                                            color = if ("photos" in uiState.pubInvalidFields) colors.errorBorder else colors.inkBlack,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        SmallWhiteAudioIcon(
                                            spokenText = "Photos, maximum 3",
                                            testTag = "partner_space_audio_photos"
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        uiState.pubExistingPhotoBase64List.forEachIndexed { idx, b64 ->
                                            val bmp = remember(b64) { ImageCompressionHelper.decodeBase64ToBitmap(b64) }
                                            Box(
                                                modifier = Modifier
                                                    .size(84.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            ) {
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onRemoveExistingPhoto(idx) },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(26.dp)
                                                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Retirer",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        uiState.pubPhotos.forEachIndexed { idx, photo ->
                                            Box(
                                                modifier = Modifier
                                                    .size(84.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            ) {
                                                AsyncImage(
                                                    model = photo.uri,
                                                    contentDescription = photo.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                IconButton(
                                                    onClick = { onRemoveNewPhoto(idx) },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(26.dp)
                                                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Retirer",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (uiState.pubPhotos.size + uiState.pubExistingPhotoBase64List.size < 3) {
                                            OutlinedButton(
                                                onClick = onPickPhotosClick,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .size(84.dp)
                                                    .testTag("partner_space_add_photo_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                                    contentDescription = "Ajouter photo",
                                                    tint = colors.brandOrange
                                                )
                                            }
                                        }
                                    }

                                    val isCreatingOrResubmitting =
                                        uiState.editingPublicationId == null || uiState.isResubmittingRejectedPub
                                    val resolvedFee = uiState.currentPublicationFeeCfa(formConfigs, activityEnum).toInt()
                                    val displayAccountPhone = accountPhoneNumber.ifBlank { partner.publicPhone }

                                    if (isCreatingOrResubmitting) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.searchBarBg,
                                            border = BorderStroke(1.dp, colors.fieldBorderDefault),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .clickable {
                                                            onIncludeWhatsappChange(!uiState.pubIncludeWhatsapp)
                                                        }
                                                ) {
                                                    Checkbox(
                                                        checked = uiState.pubIncludeWhatsapp,
                                                        onCheckedChange = onIncludeWhatsappChange,
                                                        colors = CheckboxDefaults.colors(
                                                            checkedColor = colors.whatsappGreen,
                                                            uncheckedColor = colors.inkBlack,
                                                            checkmarkColor = colors.pureWhite
                                                        ),
                                                        modifier = Modifier.testTag("partner_space_whatsapp_checkbox")
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = stringResource(R.string.whatsapp_call_option_checkbox),
                                                        color = colors.inkBlack,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 14.sp,
                                                            lineHeight = 19.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    SmallWhiteAudioIcon(
                                                        spokenText = stringResource(R.string.whatsapp_call_option_checkbox),
                                                        testTag = "partner_space_audio_whatsapp_option"
                                                    )
                                                }
                                                if (displayAccountPhone.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = stringResource(
                                                            R.string.boutique_whatsapp_account_number,
                                                            displayAccountPhone
                                                        ),
                                                        color = colors.cardSubtitle,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                                        modifier = Modifier.padding(start = 12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Button(
                                        onClick = {
                                            onSubmitOrEditClick(partner) {
                                                selectedTab = 1
                                            }
                                        },
                                        enabled = !uiState.isProcessingPubAction,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.greenPrimary,
                                            contentColor = colors.pureWhite
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("partner_space_publish_button")
                                    ) {
                                        if (uiState.isProcessingPubAction) {
                                            CircularProgressIndicator(
                                                color = colors.pureWhite,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Publish,
                                                contentDescription = null,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = if (!isCreatingOrResubmitting) {
                                                "Enregistrer les modifications"
                                            } else {
                                                stringResource(R.string.partner_space_publish_cta_format, resolvedFee)
                                            },
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                if (displayedPublications.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.pureWhite,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Vous n'avez aucune publication dans Mon Espace pour le moment.",
                                            color = colors.cardSubtitle,
                                            modifier = Modifier.padding(18.dp)
                                        )
                                    }
                                } else {
                                    displayedPublications.forEach { pub ->
                                        val isPubExpired = pub.isExpired(nowMs)
                                        val modStatus = ModerationStatus.fromFirestore(
                                            pub.moderationStatus,
                                            pub.visibility
                                        )
                                        val borderColor = when {
                                            pub.hiddenByAdmin || modStatus == ModerationStatus.REFUSEE -> colors.errorBorder
                                            modStatus == ModerationStatus.EN_ATTENTE_PAIEMENT ||
                                                modStatus == ModerationStatus.EN_ATTENTE_VALIDATION -> colors.brandOrange
                                            else -> colors.greenPrimary.copy(alpha = 0.45f)
                                        }
                                        val pubCardContent: @Composable () -> Unit = {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = colors.pureWhite,
                                                border = BorderStroke(1.2.dp, borderColor),
                                                shadowElevation = 4.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("partner_my_pub_card_${pub.id}")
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
                                                    Text(
                                                        text = pub.title,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = colors.inkBlack,
                                                        fontSize = 15.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    ModerationStatusBadge(status = modStatus)
                                                    IconButton(
                                                        onClick = { pubPendingDelete = pub },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("partner_pub_delete_icon_${pub.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Delete,
                                                            contentDescription = stringResource(R.string.cd_delete_item),
                                                            tint = colors.errorBorder,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                if (pub.hiddenByAdmin) {
                                                    Surface(shape = CircleShape, color = colors.errorBorder) {
                                                        Text(
                                                            text = "Masquée par l'admin",
                                                            color = colors.pureWhite,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                val formattedPubPrice = if (pub.hasPrice && pub.priceText.isNotBlank()) {
                                                    formatAmountWithCfa(pub.priceText)
                                                } else {
                                                    ""
                                                }
                                                if (formattedPubPrice.isNotEmpty()) {
                                                    Text(
                                                        text = formattedPubPrice,
                                                        color = colors.boutiqueBlue,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        modifier = Modifier.testTag("partner_space_post_price_${pub.id}")
                                                    )
                                                }
                                                Text(
                                                    text = pub.description,
                                                    color = colors.cardSubtitle,
                                                    fontSize = 13.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (modStatus == ModerationStatus.REFUSEE) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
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
                                                            if (pub.rejectionReason.isNotBlank()) {
                                                                Text(
                                                                    text = stringResource(R.string.user_refusal_reason_prefix, pub.rejectionReason),
                                                                    color = colors.inkBlack,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 12.sp
                                                                )
                                                            }
                                                            if (pub.rejectionMessage.isNotBlank()) {
                                                                Text(
                                                                    text = stringResource(R.string.user_refusal_message_prefix, pub.rejectionMessage),
                                                                    color = colors.inkBlack,
                                                                    fontSize = 12.sp,
                                                                    lineHeight = 17.sp
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Button(
                                                        onClick = {
                                                            onResubmitRejectedPublication(pub)
                                                            selectedTab = 0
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
                                                            .testTag("partner_pub_retry_${pub.id}")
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
                                                } else if (modStatus == ModerationStatus.EN_ATTENTE_VALIDATION) {
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = colors.pendingAmberBg,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.user_pending_validation_desc),
                                                            color = colors.pendingAmberText,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            modifier = Modifier.padding(10.dp)
                                                        )
                                                    }
                                                } else if (pub.visibility == "pending_payment") {
                                                    val isPaymentRejected = pub.paymentStatus == PartnershipPaymentStatus.REJETE.firestoreValue
                                                    val pendingFee = if (pub.feeCfa > 0L) {
                                                        pub.feeCfa.toInt()
                                                    } else if (pub.showWhatsapp) {
                                                        PartnershipFormConfig.PUBLICATION_WITH_WHATSAPP_FEE_CFA.toInt()
                                                    } else {
                                                        PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA.toInt()
                                                    }
                                                    if (isPaymentRejected) {
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = colors.refusalRedBg,
                                                            border = BorderStroke(1.dp, colors.errorBorder.copy(alpha = 0.45f)),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(
                                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                                modifier = Modifier.padding(10.dp)
                                                            ) {
                                                                Text(
                                                                    text = stringResource(R.string.payment_invalid_status_banner),
                                                                    color = colors.errorText,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 12.5.sp
                                                                )
                                                                if (pub.rejectionReason.isNotBlank()) {
                                                                    Text(
                                                                        text = stringResource(
                                                                            R.string.payment_invalid_reason_format,
                                                                            pub.rejectionReason
                                                                        ),
                                                                        color = colors.inkBlack,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 12.sp
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Button(
                                                        onClick = { onResumePendingPayment(pub) },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = colors.brandOrange,
                                                            contentColor = colors.pureWhite
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 48.dp)
                                                    ) {
                                                        Text(
                                                            text = if (isPaymentRejected) {
                                                                "${stringResource(R.string.payment_invalid_retry_cta)} ($pendingFee F CFA)"
                                                            } else {
                                                                "Finaliser le paiement ($pendingFee F CFA)"
                                                            },
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    }
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    if (modStatus == ModerationStatus.ACCEPTEE ||
                                                        modStatus == ModerationStatus.EN_ATTENTE_PAIEMENT
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                if (modStatus == ModerationStatus.EN_ATTENTE_PAIEMENT) {
                                                                    onResubmitRejectedPublication(pub)
                                                                } else {
                                                                    onEditPublication(pub)
                                                                }
                                                                selectedTab = 0
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .defaultMinSize(minHeight = 48.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Modifier")
                                                        }
                                                    }
                                                    OutlinedButton(
                                                        onClick = { pubPendingDelete = pub },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minHeight = 48.dp)
                                                            .testTag("partner_pub_delete_${pub.id}")
                                                    ) {
                                                        Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Supprimer")
                                                    }
                                                }
                                            }
                                        }
                                        }
                                        if (isPubExpired) {
                                            PublicationExpiredOwnerOverlay(
                                                onReactivate = {
                                                    onResubmitRejectedPublication(pub)
                                                    selectedTab = 0
                                                },
                                                onRetire = { pubPendingDelete = pub },
                                                cornerShape = RoundedCornerShape(16.dp),
                                                tagSuffix = "partner_mine_${pub.id}"
                                            ) {
                                                pubCardContent()
                                            }
                                        } else {
                                            pubCardContent()
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }

                        else -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                if (displayedPayments.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.pureWhite,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Aucun paiement enregistré pour votre espace.",
                                            color = colors.cardSubtitle,
                                            modifier = Modifier.padding(18.dp)
                                        )
                                    }
                                } else {
                                    displayedPayments.forEach { pay ->
                                        val st = PartnershipPaymentStatus.fromFirestore(pay.status)
                                        val tp = PartnershipPaymentType.fromFirestore(pay.type)
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = colors.pureWhite,
                                            shadowElevation = 3.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.padding(14.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Payments,
                                                    contentDescription = null,
                                                    tint = colors.boutiqueBlue
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = tp.label,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.inkBlack,
                                                        fontSize = 14.sp
                                                    )
                                                    Text(
                                                        text = "Montant : ${pay.amountCfa} F CFA · Statut : ${st.label}",
                                                        color = colors.cardSubtitle,
                                                        fontSize = 12.5.sp
                                                    )
                                                    if (pay.waveReference.isNotBlank()) {
                                                        Text(
                                                            text = "Réf. Wave : ${pay.waveReference}",
                                                            color = colors.greenDark,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { paymentPendingDelete = pay },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("partner_payment_delete_${pay.id}")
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
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    pubPendingDelete?.let { target ->
        if (target.isExpired(nowMs)) {
            ExpiredPublicationDeleteConfirmationDialog(
                onConfirmDelete = {
                    pubPendingDelete = null
                    onDeletePublication(target.id)
                },
                onDismiss = { pubPendingDelete = null }
            )
        } else {
            AlertDialog(
                onDismissRequest = { pubPendingDelete = null },
                containerColor = colors.pureWhite,
                title = {
                    Text(
                        text = stringResource(
                            if (ModerationStatus.fromFirestore(target.moderationStatus, target.visibility) == ModerationStatus.REFUSEE) {
                                R.string.refused_delete_dialog_title
                            } else {
                                R.string.apercu_delete_title
                            }
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBlack
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.refused_delete_dialog_message),
                        color = colors.cardSubtitle,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pubPendingDelete = null
                            onDeletePublication(target.id)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.errorBorder,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("partner_pub_delete_confirm_button")
                    ) {
                        Text(stringResource(R.string.refused_delete_confirm), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { pubPendingDelete = null },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("partner_pub_delete_cancel_button")
                    ) {
                        Text(stringResource(R.string.apercu_delete_cancel), color = colors.inkBlack)
                    }
                },
                modifier = Modifier.testTag("partner_pub_delete_confirm_dialog")
            )
        }
    }

    paymentPendingDelete?.let { targetPay ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_payment_delete_dialog_title),
            message = stringResource(
                R.string.admin_payment_delete_dialog_message,
                "${targetPay.amountCfa} F CFA"
            ),
            onConfirm = {
                paymentPendingDelete = null
                onDeletePayment(targetPay.id)
            },
            onDismiss = { paymentPendingDelete = null },
            dialogTag = "partner_payment_delete_dialog"
        )
    }

    spacePendingDelete?.let { (targetPartnerId, targetName) ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.partner_dossier_delete_title),
            message = stringResource(R.string.partner_dossier_delete_message, targetName),
            onConfirm = {
                spacePendingDelete = null
                onDeletePartnerSpace(targetPartnerId) {
                    if (partner?.partnerId == targetPartnerId && activatedSpaces.size <= 1) {
                        onBack()
                    }
                }
            },
            onDismiss = { spacePendingDelete = null },
            dialogTag = "partner_dossier_delete_dialog"
        )
    }
}
