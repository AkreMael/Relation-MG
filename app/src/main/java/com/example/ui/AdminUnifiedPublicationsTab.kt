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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.ImageCompressionHelper
import com.example.data.ModerationStatus
import com.example.data.ModerationVisibility
import com.example.data.PartnerPublication
import com.example.data.ServiceProvider
import com.example.data.formatAmountWithCfa
import com.example.ui.components.AdminRefusalDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.IndependentPhotoPreviewWindow
import com.example.ui.components.ModerationStatusBadge
import com.example.ui.components.PhotoPreviewRequest
import com.example.ui.theme.LocalRelationColors
import kotlin.math.roundToInt

private enum class AdminPubFilter {
    ALL,
    PENDING,
    PROVIDERS,
    BOUTIQUE,
    PARTNERS
}

private enum class AdminPubSourceType {
    PROVIDER,
    BOUTIQUE,
    PARTNER
}

private data class UnifiedAdminPubItem(
    val compositeKey: String,
    val rawId: String,
    val sourceType: AdminPubSourceType,
    val sourceLabel: String,
    val ownerName: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val priceOrFeeSummary: String,
    val locationOrContact: String,
    val photos: List<String>,
    val moderationStatus: ModerationStatus,
    val visibility: String,
    val hiddenByAdmin: Boolean,
    val rejectionReason: String,
    val rejectionMessage: String,
    val sortEpochMs: Long,
    val partnerPublication: PartnerPublication? = null
)

@Composable
fun AdminUnifiedPublicationsTab(
    partnerPublications: List<PartnerPublication>,
    providers: List<ServiceProvider>,
    boutiqueListings: List<BoutiqueListing>,
    onAcceptProvider: (ServiceProvider) -> Unit,
    onRejectProvider: (ServiceProvider, reason: String, message: String) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onAcceptBoutiqueListing: (BoutiqueListing) -> Unit,
    onRejectBoutiqueListing: (BoutiqueListing, reason: String, message: String) -> Unit,
    onDeleteBoutiqueListing: (String) -> Unit,
    onAcceptPartnerPublication: (PartnerPublication) -> Unit,
    onRejectPartnerPublication: (PartnerPublication, reason: String, message: String) -> Unit,
    onTogglePartnerHidden: (PartnerPublication) -> Unit,
    onDeletePartnerPublication: (String) -> Unit
) {
    val colors = LocalRelationColors.current
    var activeFilter by remember { mutableStateOf(AdminPubFilter.ALL) }
    var optimisticAcceptedKeys by remember { mutableStateOf(setOf<String>()) }
    var refusalTarget by remember { mutableStateOf<UnifiedAdminPubItem?>(null) }
    var deleteTarget by remember { mutableStateOf<UnifiedAdminPubItem?>(null) }
    var activePhotoPreview by remember { mutableStateOf<PhotoPreviewRequest?>(null) }

    val allItems = remember(providers, boutiqueListings, partnerPublications) {
        val list = mutableListOf<UnifiedAdminPubItem>()

        providers.forEach { p ->
            val st = resolveModerationStatus(p.moderationStatus, p.visibility)
            val targetBadge = when (p.targetType) {
                com.example.data.WorkerProviderTargetType.RELATIVE -> " · Proche"
                com.example.data.WorkerProviderTargetType.SELF -> " · Soi-même"
                else -> ""
            }
            val contactLine = buildString {
                append("${p.ville} · Zone : ${p.zone}")
                if (p.contactPhone.isNotBlank()) {
                    append(" · Tél : ${p.contactPhone}")
                }
            }
            list += UnifiedAdminPubItem(
                compositeKey = "provider_${p.id}",
                rawId = p.id,
                sourceType = AdminPubSourceType.PROVIDER,
                sourceLabel = "Prestataire$targetBadge · ${p.domaine.ifBlank { "Service" }}",
                ownerName = p.nom.ifBlank { "Utilisateur" },
                title = p.metier.ifBlank { p.domaine.ifBlank { "Profil prestataire" } },
                subtitle = listOfNotNull(
                    p.experience.takeIf { it.isNotBlank() }?.let { "Expérience : $it" },
                    p.dispo.takeIf { it.isNotBlank() }?.let { "Dispo : $it" }
                ).joinToString(" · ").ifBlank { p.ville },
                description = p.presentation,
                priceOrFeeSummary = "Mise en ligne : 290 F CFA",
                locationOrContact = contactLine,
                photos = p.photoDataList,
                moderationStatus = st,
                visibility = p.visibility,
                hiddenByAdmin = false,
                rejectionReason = p.rejectionReason,
                rejectionMessage = p.rejectionMessage,
                sortEpochMs = p.createdAt?.toDate()?.time ?: 0L
            )
        }

        boutiqueListings.forEach { b ->
            val st = resolveModerationStatus(b.moderationStatus, b.visibility)
            val cat = BoutiqueCategory.fromFirestore(b.category)
            val catTitle = when (cat) {
                BoutiqueCategory.AFFICHES -> "Affiches"
                BoutiqueCategory.LOCATION -> "Location"
                BoutiqueCategory.VENTE -> "Vente"
                BoutiqueCategory.IMMOBILIER -> "Immobilier"
                BoutiqueCategory.RESIDENCE -> "résidence"
                BoutiqueCategory.HOTEL -> "hôtel"
                BoutiqueCategory.RESTAURANT -> "restaurant"
            }
            val contactLine = buildString {
                if (b.location.isNotBlank()) append(b.location)
                if (b.contactPhone.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append("Tél : ${b.contactPhone}")
                }
            }
            list += UnifiedAdminPubItem(
                compositeKey = "boutique_${b.id}",
                rawId = b.id,
                sourceType = AdminPubSourceType.BOUTIQUE,
                sourceLabel = "Boutique · $catTitle",
                ownerName = b.ownerName.ifBlank { "Utilisateur" },
                title = b.title.ifBlank { "Annonce Boutique" },
                subtitle = if (b.servicesInfo.isNotBlank()) "Services : ${b.servicesInfo}" else b.propertyType,
                description = b.description,
                priceOrFeeSummary = buildString {
                    val formattedBoutiquePrice = formatAmountWithCfa(b.priceText)
                    if (formattedBoutiquePrice.isNotBlank()) {
                        append(formattedBoutiquePrice)
                        append(" · ")
                    }
                    append("Frais : ${b.totalFee} F CFA")
                },
                locationOrContact = contactLine,
                photos = b.photoDataList,
                moderationStatus = st,
                visibility = b.visibility,
                hiddenByAdmin = false,
                rejectionReason = b.rejectionReason,
                rejectionMessage = b.rejectionMessage,
                sortEpochMs = b.createdAt?.toDate()?.time ?: 0L
            )
        }

        partnerPublications.forEach { pub ->
            val st = resolveModerationStatus(pub.moderationStatus, pub.visibility)
            list += UnifiedAdminPubItem(
                compositeKey = "partner_${pub.id}",
                rawId = pub.id,
                sourceType = AdminPubSourceType.PARTNER,
                sourceLabel = "Partenaire · ${pub.categoryTag.ifBlank { "Offre" }}",
                ownerName = pub.companyName.ifBlank { "Partenaire" },
                title = pub.title.ifBlank { "Publication partenaire" },
                subtitle = pub.city,
                description = pub.description,
                priceOrFeeSummary = if (pub.hasPrice && pub.priceText.isNotBlank()) {
                    "${formatAmountWithCfa(pub.priceText)} · Frais : ${pub.feeCfa} F CFA"
                } else {
                    "Frais : ${pub.feeCfa} F CFA"
                },
                locationOrContact = listOf(pub.city, pub.contactPhone).filter { it.isNotBlank() }.joinToString(" · "),
                photos = pub.photoDataList,
                moderationStatus = st,
                visibility = pub.visibility,
                hiddenByAdmin = pub.hiddenByAdmin,
                rejectionReason = pub.rejectionReason,
                rejectionMessage = pub.rejectionMessage,
                sortEpochMs = pub.createdAt?.toDate()?.time ?: 0L,
                partnerPublication = pub
            )
        }

        list.sortedWith(
            compareBy<UnifiedAdminPubItem> {
                when (it.moderationStatus) {
                    ModerationStatus.EN_ATTENTE_VALIDATION -> 0
                    ModerationStatus.EN_ATTENTE_PAIEMENT -> 1
                    ModerationStatus.REFUSEE -> 2
                    ModerationStatus.ACCEPTEE -> 3
                }
            }.thenByDescending { it.sortEpochMs }
        )
    }

    val pendingCount = remember(allItems) {
        allItems.count { it.moderationStatus == ModerationStatus.EN_ATTENTE_VALIDATION }
    }

    val filtered = remember(allItems, activeFilter) {
        when (activeFilter) {
            AdminPubFilter.ALL -> allItems
            AdminPubFilter.PENDING -> allItems.filter { it.moderationStatus == ModerationStatus.EN_ATTENTE_VALIDATION }
            AdminPubFilter.PROVIDERS -> allItems.filter { it.sourceType == AdminPubSourceType.PROVIDER }
            AdminPubFilter.BOUTIQUE -> allItems.filter { it.sourceType == AdminPubSourceType.BOUTIQUE }
            AdminPubFilter.PARTNERS -> allItems.filter { it.sourceType == AdminPubSourceType.PARTNER }
        }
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
            AdminPubFilterChip(
                label = "Toutes (${allItems.size})",
                selected = activeFilter == AdminPubFilter.ALL,
                onClick = { activeFilter = AdminPubFilter.ALL },
                testTag = "admin_pub_filter_all"
            )
            AdminPubFilterChip(
                label = "En attente ($pendingCount)",
                selected = activeFilter == AdminPubFilter.PENDING,
                onClick = { activeFilter = AdminPubFilter.PENDING },
                testTag = "admin_pub_filter_pending"
            )
            AdminPubFilterChip(
                label = "Prestataires (${providers.size})",
                selected = activeFilter == AdminPubFilter.PROVIDERS,
                onClick = { activeFilter = AdminPubFilter.PROVIDERS },
                testTag = "admin_pub_filter_providers"
            )
            AdminPubFilterChip(
                label = "Boutique (${boutiqueListings.size})",
                selected = activeFilter == AdminPubFilter.BOUTIQUE,
                onClick = { activeFilter = AdminPubFilter.BOUTIQUE },
                testTag = "admin_pub_filter_boutique"
            )
            AdminPubFilterChip(
                label = "Partenaires (${partnerPublications.size})",
                selected = activeFilter == AdminPubFilter.PARTNERS,
                onClick = { activeFilter = AdminPubFilter.PARTNERS },
                testTag = "admin_pub_filter_partners"
            )
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.pureWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Aucune publication correspondante dans cette file.",
                    color = colors.cardSubtitle,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            filtered.forEach { item ->
                val isAccepted = item.moderationStatus == ModerationStatus.ACCEPTEE ||
                    item.visibility == ModerationVisibility.PUBLIC ||
                    item.compositeKey in optimisticAcceptedKeys

                val cardTestTag = if (item.sourceType == AdminPubSourceType.PARTNER) {
                    "admin_pub_card_${item.rawId}"
                } else {
                    "admin_pub_card_${item.compositeKey}"
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.pureWhite,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(cardTestTag)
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
                            Surface(
                                shape = CircleShape,
                                color = colors.boutiqueBlue.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = item.sourceLabel,
                                    color = colors.boutiqueBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ModerationStatusBadge(status = item.moderationStatus)
                                IconButton(
                                    onClick = { deleteTarget = item },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("admin_unified_pub_delete_icon_${item.compositeKey}")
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

                        // User's Name + Chosen Title clearly displayed
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = colors.brandOrange,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = item.ownerName,
                                color = colors.inkBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = item.title,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = colors.inkBlack
                        )

                        if (item.priceOrFeeSummary.isNotBlank()) {
                            Text(
                                text = item.priceOrFeeSummary,
                                color = colors.greenDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        if (item.subtitle.isNotBlank()) {
                            Text(
                                text = item.subtitle,
                                color = colors.boutiqueBlue,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (item.locationOrContact.isNotBlank()) {
                            Text(
                                text = item.locationOrContact,
                                color = colors.cardSubtitle,
                                fontSize = 12.sp
                            )
                        }

                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                color = colors.cardSubtitle,
                                fontSize = 12.5.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (item.photos.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                item.photos.forEachIndexed { idx, b64 ->
                                    val bmp = remember(b64) { ImageCompressionHelper.decodeBase64ToBitmap(b64) }
                                    var bottomPx by remember { mutableStateOf(0) }
                                    if (bmp != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .onGloballyPositioned { coords ->
                                                    bottomPx = coords.boundsInWindow().bottom.roundToInt()
                                                }
                                                .clickable {
                                                    activePhotoPreview = PhotoPreviewRequest(
                                                        itemId = item.compositeKey,
                                                        title = item.title,
                                                        photos = item.photos,
                                                        initialPage = idx,
                                                        anchorBottomOnScreenPx = bottomPx
                                                    )
                                                }
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "${item.title} photo ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (item.moderationStatus == ModerationStatus.REFUSEE &&
                            (item.rejectionReason.isNotBlank() || item.rejectionMessage.isNotBlank())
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
                                    if (item.rejectionReason.isNotBlank()) {
                                        Text(
                                            text = "Motif : ${item.rejectionReason}",
                                            color = colors.errorText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (item.rejectionMessage.isNotBlank()) {
                                        Text(
                                            text = item.rejectionMessage,
                                            color = colors.inkBlack,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Accept / Reject Buttons
                        if (item.moderationStatus != ModerationStatus.EN_ATTENTE_PAIEMENT) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        optimisticAcceptedKeys = optimisticAcceptedKeys + item.compositeKey
                                        when (item.sourceType) {
                                            AdminPubSourceType.PROVIDER -> {
                                                providers.firstOrNull { it.id == item.rawId }
                                                    ?.let(onAcceptProvider)
                                            }
                                            AdminPubSourceType.BOUTIQUE -> {
                                                boutiqueListings.firstOrNull { it.id == item.rawId }
                                                    ?.let(onAcceptBoutiqueListing)
                                            }
                                            AdminPubSourceType.PARTNER -> {
                                                item.partnerPublication?.let(onAcceptPartnerPublication)
                                            }
                                        }
                                    },
                                    enabled = !isAccepted,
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
                                        .testTag("admin_accept_pub_${item.compositeKey}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isAccepted) {
                                            stringResource(R.string.admin_btn_already_accepted)
                                        } else {
                                            stringResource(R.string.admin_btn_accept)
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { refusalTarget = item },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                    border = BorderStroke(1.5.dp, colors.errorBorder),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("admin_reject_pub_${item.compositeKey}")
                                ) {
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.admin_btn_reject),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Hide / Delete Controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (item.sourceType == AdminPubSourceType.PARTNER && item.partnerPublication != null) {
                                OutlinedButton(
                                    onClick = { onTogglePartnerHidden(item.partnerPublication) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("admin_pub_hide_${item.rawId}")
                                ) {
                                    Icon(
                                        imageVector = if (item.hiddenByAdmin) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (item.hiddenByAdmin) "Rétablir" else "Masquer",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { deleteTarget = item },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(
                                        if (item.sourceType == AdminPubSourceType.PARTNER) {
                                            "admin_pub_delete_${item.rawId}"
                                        } else {
                                            "admin_pub_delete_${item.compositeKey}"
                                        }
                                    )
                            ) {
                                Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Supprimer",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    val pendingRefusal = refusalTarget
    if (pendingRefusal != null) {
        AdminRefusalDialog(
            targetTitle = pendingRefusal.title,
            ownerName = pendingRefusal.ownerName,
            onDismiss = { refusalTarget = null },
            onSubmitRefusal = { reason, message ->
                optimisticAcceptedKeys = optimisticAcceptedKeys - pendingRefusal.compositeKey
                when (pendingRefusal.sourceType) {
                    AdminPubSourceType.PROVIDER -> {
                        providers.firstOrNull { it.id == pendingRefusal.rawId }?.let {
                            onRejectProvider(it, reason, message)
                        }
                    }
                    AdminPubSourceType.BOUTIQUE -> {
                        boutiqueListings.firstOrNull { it.id == pendingRefusal.rawId }?.let {
                            onRejectBoutiqueListing(it, reason, message)
                        }
                    }
                    AdminPubSourceType.PARTNER -> {
                        pendingRefusal.partnerPublication?.let {
                            onRejectPartnerPublication(it, reason, message)
                        }
                    }
                }
                refusalTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_pub_delete_dialog_title),
            message = stringResource(R.string.admin_pub_delete_dialog_message, target.title),
            onConfirm = {
                deleteTarget = null
                when (target.sourceType) {
                    AdminPubSourceType.PROVIDER -> onDeleteProvider(target.rawId)
                    AdminPubSourceType.BOUTIQUE -> onDeleteBoutiqueListing(target.rawId)
                    AdminPubSourceType.PARTNER -> onDeletePartnerPublication(target.rawId)
                }
            },
            onDismiss = { deleteTarget = null },
            confirmLabel = stringResource(R.string.refused_delete_confirm),
            cancelLabel = stringResource(R.string.apercu_delete_cancel),
            dialogTag = "admin_unified_delete_dialog",
            confirmTag = "admin_unified_delete_confirm_button",
            cancelTag = "admin_unified_delete_cancel_button"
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
private fun AdminPubFilterChip(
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
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.boutiqueBlue,
            selectedLabelColor = colors.pureWhite,
            containerColor = colors.pureWhite,
            labelColor = colors.inkBlack
        ),
        modifier = Modifier.testTag(testTag)
    )
}

internal fun resolveModerationStatus(moderationStatus: String, visibility: String): ModerationStatus {
    return when {
        moderationStatus.isNotBlank() -> ModerationStatus.fromFirestore(moderationStatus)
        visibility == ModerationVisibility.PUBLIC -> ModerationStatus.ACCEPTEE
        visibility == ModerationVisibility.REJECTED -> ModerationStatus.REFUSEE
        visibility == ModerationVisibility.PENDING_PAYMENT -> ModerationStatus.EN_ATTENTE_PAIEMENT
        else -> ModerationStatus.EN_ATTENTE_VALIDATION
    }
}
