package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ImageCompressionHelper
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.ui.StreamUiState
import com.example.ui.theme.LocalRelationColors

@Composable
fun OptionalPartnerSelectorSection(
    publicPartnersState: StreamUiState<List<PartnerPublicProfile>>,
    selectedPartnerId: String,
    selectedPartnerName: String,
    selectedPartnerLogo: String,
    onSelectPartner: (PartnerPublicProfile) -> Unit,
    onClearPartner: () -> Unit,
    currentUserId: String = "",
    excludedPartnerIds: Set<String> = emptySet(),
    useWhiteCardChrome: Boolean = true,
    testTagPrefix: String = "form",
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    var isExpanded by remember { mutableStateOf(false) }

    val allPublicPartners = (publicPartnersState as? StreamUiState.Success)?.data.orEmpty()
    val isSelectedPartnerExcluded = remember(selectedPartnerId, allPublicPartners, currentUserId, excludedPartnerIds) {
        selectedPartnerId.isNotBlank() && (
            selectedPartnerId in excludedPartnerIds ||
                allPublicPartners.any { partner ->
                    val resolvedId = partner.partnerId.ifBlank { partner.id }
                    resolvedId == selectedPartnerId &&
                        currentUserId.isNotBlank() &&
                        partner.ownerUid == currentUserId
                }
            )
    }

    LaunchedEffect(isSelectedPartnerExcluded, selectedPartnerId) {
        if (isSelectedPartnerExcluded) {
            onClearPartner()
        }
    }

    val cardColor = colors.pureWhite
    val borderStroke = BorderStroke(1.dp, colors.fieldBorderDefault)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardColor,
        border = borderStroke,
        shadowElevation = if (useWhiteCardChrome) 3.dp else 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Surface(
                onClick = { isExpanded = !isExpanded },
                shape = RoundedCornerShape(12.dp),
                color = colors.boutiqueBlue.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, colors.boutiqueBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("${testTagPrefix}_add_partner_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Handshake,
                            contentDescription = null,
                            tint = colors.brandOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.add_partner_optional_cta),
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        SmallWhiteAudioIcon(
                            spokenText = "${stringResource(R.string.add_partner_optional_cta)}. ${stringResource(R.string.add_partner_optional_hint)}",
                            testTag = "${testTagPrefix}_partner_audio_icon"
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = stringResource(R.string.add_partner_optional_cta),
                        tint = colors.brandOrange,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.add_partner_optional_hint),
                color = colors.cardSubtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            )

            if (selectedPartnerId.isNotBlank() && selectedPartnerName.isNotBlank() && !isSelectedPartnerExcluded) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.greenPrimary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_selected_partner_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        PartnerLogoThumbnail(
                            logoBase64 = selectedPartnerLogo,
                            companyName = selectedPartnerName,
                            sizeDp = 30
                        )
                        Text(
                            text = selectedPartnerName,
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearPartner,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("${testTagPrefix}_clear_partner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.add_partner_clear_cta),
                                tint = colors.errorText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("${testTagPrefix}_partner_list_container")
                ) {
                    HorizontalDivider(color = colors.recapDivider)

                    when (publicPartnersState) {
                        is StreamUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.brandOrange,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.add_partner_loading),
                                    color = colors.cardSubtitle,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        is StreamUiState.Error -> {
                            Text(
                                text = publicPartnersState.message,
                                color = colors.errorText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }

                        is StreamUiState.Success -> {
                            val allPartners = publicPartnersState.data
                            val partners = remember(allPartners, currentUserId, excludedPartnerIds) {
                                allPartners.filter { partner ->
                                    val resolvedId = partner.partnerId.ifBlank { partner.id }
                                    val isSameOwner = currentUserId.isNotBlank() && partner.ownerUid == currentUserId
                                    val isExcludedId = resolvedId.isNotBlank() && resolvedId in excludedPartnerIds
                                    !isSameOwner && !isExcludedId
                                }
                            }
                            if (partners.isEmpty()) {
                                Text(
                                    text = stringResource(
                                        if (allPartners.isEmpty()) R.string.add_partner_empty_list
                                        else R.string.add_partner_empty_others
                                    ),
                                    color = colors.cardSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp
                                    ),
                                    modifier = Modifier
                                        .padding(vertical = 8.dp)
                                        .testTag("${testTagPrefix}_partner_empty_text")
                                )
                            } else {
                                partners.forEach { partner ->
                                    val resolvedId = partner.partnerId.ifBlank { partner.id }
                                    val isSelected = resolvedId == selectedPartnerId
                                    val subtitle = listOf(
                                        PartnerActivityType.fromFirestore(partner.activityType).shortLabel,
                                        partner.city
                                    ).filter { it.isNotBlank() }.joinToString(" · ")

                                    Surface(
                                        onClick = {
                                            if (isSelected) {
                                                onClearPartner()
                                            } else {
                                                onSelectPartner(partner)
                                                isExpanded = false
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) {
                                            colors.greenPrimary.copy(alpha = 0.14f)
                                        } else {
                                            colors.peachFill.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                colors.greenPrimary
                                            } else {
                                                colors.peachBorder.copy(alpha = 0.55f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("${testTagPrefix}_partner_option_$resolvedId")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            PartnerLogoThumbnail(
                                                logoBase64 = partner.logoBase64,
                                                companyName = partner.companyName,
                                                sizeDp = 34
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = partner.companyName,
                                                    color = colors.inkBlack,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (subtitle.isNotBlank()) {
                                                    Text(
                                                        text = subtitle,
                                                        color = colors.cardSubtitle,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontSize = 12.sp
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = colors.greenPrimary,
                                                    modifier = Modifier.size(20.dp)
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssociatedPartnerRow(
    partnerId: String,
    partnerName: String,
    partnerLogoBase64: String,
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit,
    compact: Boolean = false,
    testTagPrefix: String = "pub",
    modifier: Modifier = Modifier
) {
    if (partnerId.isBlank() || partnerName.isBlank()) return

    val colors = LocalRelationColors.current
    val livePartner = remember(publicPartners, partnerId) {
        publicPartners.firstOrNull { it.partnerId.ifBlank { it.id } == partnerId }
    }
    val resolvedName = livePartner?.companyName?.ifBlank { partnerName } ?: partnerName
    val resolvedLogo = livePartner?.logoBase64?.ifBlank { partnerLogoBase64 } ?: partnerLogoBase64

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_associated_partner_row")
    ) {
        Text(
            text = stringResource(R.string.associated_partner_label),
            color = colors.cardSubtitle,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 9.5.sp else 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = Modifier.align(Alignment.CenterVertically)
        )

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.peachFill.copy(alpha = 0.58f),
            border = BorderStroke(0.75.dp, colors.brandOrange.copy(alpha = 0.28f)),
            modifier = Modifier.align(Alignment.CenterVertically)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    horizontal = if (compact) 5.dp else 6.dp,
                    vertical = if (compact) 2.dp else 2.5.dp
                )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clickable { onOpenPartner(partnerId) }
                        .padding(end = 4.dp)
                        .testTag("${testTagPrefix}_partner_logo")
                ) {
                    PartnerLogoThumbnail(
                        logoBase64 = resolvedLogo,
                        companyName = resolvedName,
                        sizeDp = if (compact) 14 else 16
                    )
                }
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .clickable { onOpenPartner(partnerId) }
                        .padding(end = 1.dp)
                        .testTag("${testTagPrefix}_partner_name")
                ) {
                    Text(
                        text = resolvedName,
                        color = colors.inkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 10.sp else 10.5.sp,
                            lineHeight = if (compact) 12.sp else 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PartnerLogoThumbnail(
    logoBase64: String,
    companyName: String,
    sizeDp: Int
) {
    val colors = LocalRelationColors.current
    val logoBitmap = remember(logoBase64) {
        if (logoBase64.isBlank()) null
        else ImageCompressionHelper.decodeBase64ToBitmap(logoBase64)?.asImageBitmap()
    }
    Surface(
        shape = CircleShape,
        color = colors.brandOrange.copy(alpha = 0.16f),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        if (logoBitmap != null) {
            Image(
                bitmap = logoBitmap,
                contentDescription = stringResource(R.string.cd_associated_partner_logo, companyName),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = stringResource(R.string.cd_associated_partner_logo, companyName),
                    tint = colors.brandOrange,
                    modifier = Modifier.size((sizeDp * 0.62f).dp)
                )
            }
        }
    }
}
