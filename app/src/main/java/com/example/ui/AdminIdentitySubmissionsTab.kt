package com.example.ui

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import com.example.data.ImageCompressionHelper
import com.example.data.RelationRepository
import com.example.data.UserProfileDoc
import com.example.ui.theme.LocalRelationColors
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminIdentityFilter {
    ALL,
    PENDING,
    VERIFIED,
    REFUSED
}

private val IDENTITY_REFUSAL_PRESETS = listOf(
    "Photo floue ou illisible",
    "Document expiré ou endommagé",
    "Recto ou verso manquant / incorrect",
    "Informations non concordantes"
)

private data class IdentityZoomPreviewRequest(
    val user: UserProfileDoc,
    val initialSide: IdCardSide
)

@Composable
fun AdminIdentitySubmissionsTab(
    submissions: List<UserProfileDoc>,
    onValidateSubmission: (userId: String) -> Unit,
    onRefuseSubmission: (userId: String, reason: String) -> Unit
) {
    val colors = LocalRelationColors.current
    var activeFilter by remember { mutableStateOf(AdminIdentityFilter.ALL) }
    var refusalTarget by remember { mutableStateOf<UserProfileDoc?>(null) }
    var zoomPreviewRequest by remember { mutableStateOf<IdentityZoomPreviewRequest?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE) }

    val pendingCount = remember(submissions) {
        submissions.count {
            it.idStatus == RelationRepository.ID_STATUS_PENDING_VALIDATION ||
                (!it.idVerified && it.idStatus.isBlank() && it.idRectoBase64.isNotBlank())
        }
    }
    val verifiedCount = remember(submissions) {
        submissions.count {
            it.idVerified || it.idStatus == RelationRepository.ID_STATUS_VERIFIED
        }
    }
    val refusedCount = remember(submissions) {
        submissions.count { it.idStatus == RelationRepository.ID_STATUS_REJECTED }
    }

    val filtered = remember(submissions, activeFilter) {
        when (activeFilter) {
            AdminIdentityFilter.ALL -> submissions
            AdminIdentityFilter.PENDING -> submissions.filter {
                it.idStatus == RelationRepository.ID_STATUS_PENDING_VALIDATION ||
                    (!it.idVerified && it.idStatus.isBlank() && it.idRectoBase64.isNotBlank())
            }
            AdminIdentityFilter.VERIFIED -> submissions.filter {
                it.idVerified || it.idStatus == RelationRepository.ID_STATUS_VERIFIED
            }
            AdminIdentityFilter.REFUSED -> submissions.filter {
                it.idStatus == RelationRepository.ID_STATUS_REJECTED
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = colors.boutiqueBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.admin_identity_section_title),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        modifier = Modifier.testTag("admin_identity_section_title")
                    )
                }
                Text(
                    text = stringResource(R.string.admin_identity_section_subtitle),
                    color = colors.cardSubtitle,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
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
                selected = activeFilter == AdminIdentityFilter.ALL,
                onClick = { activeFilter = AdminIdentityFilter.ALL },
                label = { Text(stringResource(R.string.admin_identity_filter_all, submissions.size)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.boutiqueBlue,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_id_filter_all")
            )
            FilterChip(
                selected = activeFilter == AdminIdentityFilter.PENDING,
                onClick = { activeFilter = AdminIdentityFilter.PENDING },
                label = { Text(stringResource(R.string.admin_identity_filter_pending, pendingCount)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.brandOrange,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_id_filter_pending")
            )
            FilterChip(
                selected = activeFilter == AdminIdentityFilter.VERIFIED,
                onClick = { activeFilter = AdminIdentityFilter.VERIFIED },
                label = { Text(stringResource(R.string.admin_identity_filter_verified, verifiedCount)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.greenPrimary,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_id_filter_verified")
            )
            FilterChip(
                selected = activeFilter == AdminIdentityFilter.REFUSED,
                onClick = { activeFilter = AdminIdentityFilter.REFUSED },
                label = { Text(stringResource(R.string.admin_identity_filter_refused, refusedCount)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.errorBorder,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_id_filter_refused")
            )
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.pureWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.admin_identity_empty),
                    color = colors.cardSubtitle,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            filtered.forEach { user ->
                val targetUid = user.userId.ifBlank { user.id }
                key(targetUid) {
                    val isVerified = user.idVerified || user.idStatus == RelationRepository.ID_STATUS_VERIFIED
                    val isRejected = user.idStatus == RelationRepository.ID_STATUS_REJECTED
                    val isPending = !isVerified && !isRejected

                    val statusBadgeBg = when {
                        isVerified -> colors.greenPrimary.copy(alpha = 0.14f)
                        isRejected -> colors.refusalRedBg
                        else -> colors.pendingAmberBg
                    }
                    val statusBadgeFg = when {
                        isVerified -> colors.greenDark
                        isRejected -> colors.errorText
                        else -> colors.pendingAmberText
                    }
                    val statusBadgeIcon = when {
                        isVerified -> Icons.Rounded.CheckCircle
                        isRejected -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.HourglassTop
                    }
                    val statusBadgeText = when {
                        isVerified -> stringResource(R.string.id_status_verified)
                        isRejected -> stringResource(R.string.id_status_rejected)
                        else -> stringResource(R.string.id_status_pending_validation)
                    }
                    val updatedText = remember(user.updatedAt, user.createdAt) {
                        val ts = user.updatedAt ?: user.createdAt
                        if (ts != null) dateFormat.format(ts.toDate()) else ""
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.pureWhite,
                        border = BorderStroke(
                            width = if (isPending) 1.5.dp else 1.dp,
                            color = when {
                                isVerified -> colors.greenPrimary.copy(alpha = 0.4f)
                                isRejected -> colors.errorBorder.copy(alpha = 0.45f)
                                else -> colors.brandOrange.copy(alpha = 0.6f)
                            }
                        ),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_id_card_$targetUid")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.nom.ifBlank { "Utilisateur" },
                                        color = colors.inkBlack,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val locationAndPhone = listOfNotNull(
                                        user.ville.takeIf { it.isNotBlank() },
                                        user.whatsapp.takeIf { it.isNotBlank() }?.let { "Tél : $it" }
                                    ).joinToString(" · ")
                                    if (locationAndPhone.isNotBlank()) {
                                        Text(
                                            text = locationAndPhone,
                                            color = colors.boutiqueBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    if (user.email.isNotBlank()) {
                                        Text(
                                            text = user.email,
                                            color = colors.cardSubtitle,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = statusBadgeBg,
                                    modifier = Modifier.testTag("admin_id_status_badge_$targetUid")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = statusBadgeIcon,
                                            contentDescription = null,
                                            tint = statusBadgeFg,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = statusBadgeText,
                                            color = statusBadgeFg,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            val docLabel = user.idDocTypes.filter { it.isNotBlank() }.joinToString(", ")
                            if (docLabel.isNotBlank() || updatedText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.searchBarBg.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        if (docLabel.isNotBlank()) {
                                            Text(
                                                text = "Type de pièce : $docLabel",
                                                color = colors.inkBlack,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                        }
                                        if (updatedText.isNotBlank()) {
                                            Text(
                                                text = "Soumis / mis à jour le $updatedText",
                                                color = colors.cardSubtitle,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // Recto / Verso clickable preview cards
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IdentityDocPreviewThumbnail(
                                    label = stringResource(R.string.admin_identity_recto_label),
                                    base64Image = user.idRectoBase64,
                                    onClick = {
                                        zoomPreviewRequest = IdentityZoomPreviewRequest(
                                            user = user,
                                            initialSide = IdCardSide.RECTO
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_id_recto_$targetUid")
                                )
                                IdentityDocPreviewThumbnail(
                                    label = stringResource(R.string.admin_identity_verso_label),
                                    base64Image = user.idVersoBase64,
                                    onClick = {
                                        zoomPreviewRequest = IdentityZoomPreviewRequest(
                                            user = user,
                                            initialSide = IdCardSide.VERSO
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_id_verso_$targetUid")
                                )
                            }

                            if (isRejected && user.idRejectionReason.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.refusalRedBg,
                                    border = BorderStroke(1.dp, colors.errorBorder.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.id_rejected_reason_format, user.idRejectionReason),
                                        color = colors.errorText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { onValidateSubmission(targetUid) },
                                    enabled = !isVerified,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.greenPrimary,
                                        contentColor = colors.pureWhite,
                                        disabledContainerColor = colors.validatedGray,
                                        disabledContentColor = colors.pureWhite
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("admin_id_validate_$targetUid")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(
                                            if (isVerified) R.string.admin_identity_validated_cta
                                            else R.string.admin_identity_validate_cta
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }

                                OutlinedButton(
                                    onClick = { refusalTarget = user },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                    border = BorderStroke(1.5.dp, colors.errorBorder),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("admin_id_refuse_$targetUid")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.admin_identity_refuse_cta),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    zoomPreviewRequest?.let { req ->
        IdentityDocumentZoomDialog(
            user = req.user,
            initialSide = req.initialSide,
            onDismiss = { zoomPreviewRequest = null }
        )
    }

    refusalTarget?.let { target ->
        val targetUid = target.userId.ifBlank { target.id }
        IdentityRefusalReasonDialog(
            userName = target.nom.ifBlank { "Utilisateur" },
            onDismiss = { refusalTarget = null },
            onConfirmRefusal = { reason ->
                refusalTarget = null
                onRefuseSubmission(targetUid, reason)
            }
        )
    }
}

@Composable
private fun IdentityDocPreviewThumbnail(
    label: String,
    base64Image: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val bitmap = remember(base64Image) {
        if (base64Image.isBlank()) null else ImageCompressionHelper.decodeBase64ToBitmap(base64Image)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = colors.inkBlack,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.55f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.searchBarBg)
                .clickable(onClick = onClick)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = label,
                    tint = colors.cardSubtitle,
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center)
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.pureBlack.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        tint = colors.pureWhite,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.admin_identity_tap_to_zoom),
                        color = colors.pureWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun IdentityDocumentZoomDialog(
    user: UserProfileDoc,
    initialSide: IdCardSide,
    onDismiss: () -> Unit
) {
    val colors = LocalRelationColors.current
    var activeSide by remember(user.userId, initialSide) { mutableStateOf(initialSide) }
    var scale by remember(activeSide) { mutableFloatStateOf(1f) }
    var offset by remember(activeSide) { mutableStateOf(Offset.Zero) }

    val activeBase64 = if (activeSide == IdCardSide.RECTO) user.idRectoBase64 else user.idVersoBase64
    val bitmap = remember(activeBase64) {
        if (activeBase64.isBlank()) null else ImageCompressionHelper.decodeBase64ToBitmap(activeBase64)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val currentDialogView = LocalView.current
        SideEffect {
            val window = (currentDialogView.parent as? DialogWindowProvider)?.window
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.pureBlack.copy(alpha = 0.94f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(14.dp)
                .testTag("admin_id_zoom_dialog")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.nom.ifBlank { "Pièce d'identité" },
                        color = colors.pureWhite,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (activeSide == IdCardSide.RECTO) {
                            stringResource(R.string.admin_identity_recto_label)
                        } else {
                            stringResource(R.string.admin_identity_verso_label)
                        },
                        color = colors.brandOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_id_zoom_close")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.pureWhite.copy(alpha = 0.16f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_photo_preview),
                                tint = colors.pureWhite
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = activeSide == IdCardSide.RECTO,
                    onClick = { activeSide = IdCardSide.RECTO },
                    label = { Text(stringResource(R.string.admin_identity_recto_label), fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.greenPrimary,
                        selectedLabelColor = colors.pureWhite,
                        containerColor = colors.pureWhite.copy(alpha = 0.14f),
                        labelColor = colors.pureWhite
                    ),
                    modifier = Modifier.testTag("admin_id_zoom_switch_recto")
                )
                FilterChip(
                    selected = activeSide == IdCardSide.VERSO,
                    onClick = { activeSide = IdCardSide.VERSO },
                    label = { Text(stringResource(R.string.admin_identity_verso_label), fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.greenPrimary,
                        selectedLabelColor = colors.pureWhite,
                        containerColor = colors.pureWhite.copy(alpha = 0.14f),
                        labelColor = colors.pureWhite
                    ),
                    modifier = Modifier.testTag("admin_id_zoom_switch_verso")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clipToBounds()
                    .background(colors.pureBlack)
                    .pointerInput(activeSide) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                offset + pan
                            } else {
                                Offset.Zero
                            }
                        }
                    }
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = user.nom,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                            .testTag("admin_id_zoom_image")
                    )
                } else {
                    Text(
                        text = "Image indisponible",
                        color = colors.pureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        scale = (scale - 0.5f).coerceAtLeast(1f)
                        if (scale <= 1f) offset = Offset.Zero
                    },
                    border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.pureWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_id_zoom_out")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_admin_identity_zoom_out)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                TextButton(
                    onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_id_zoom_reset")
                ) {
                    Text(
                        text = "${(scale * 100).toInt()}%",
                        color = colors.pureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                OutlinedButton(
                    onClick = { scale = (scale + 0.5f).coerceAtMost(5f) },
                    border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.pureWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_id_zoom_in")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_admin_identity_zoom_in)
                    )
                }
            }
        }
    }
}

@Composable
private fun IdentityRefusalReasonDialog(
    userName: String,
    onDismiss: () -> Unit,
    onConfirmRefusal: (String) -> Unit
) {
    val colors = LocalRelationColors.current
    var reasonText by remember { mutableStateOf(IDENTITY_REFUSAL_PRESETS.first()) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        ),
        containerColor = colors.pureWhite,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.admin_identity_refusal_dialog_title),
                    color = colors.errorText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    text = userName,
                    color = colors.boutiqueBlue,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    IDENTITY_REFUSAL_PRESETS.forEachIndexed { idx, preset ->
                        FilterChip(
                            selected = reasonText.trim() == preset,
                            onClick = {
                                reasonText = preset
                                showError = false
                            },
                            label = { Text(preset, fontSize = 11.5.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.errorBorder,
                                selectedLabelColor = colors.pureWhite
                            ),
                            modifier = Modifier.testTag("admin_id_refusal_preset_$idx")
                        )
                    }
                }

                OutlinedTextField(
                    value = reasonText,
                    onValueChange = {
                        reasonText = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.admin_identity_refusal_reason_label)) },
                    placeholder = {
                        Text(stringResource(R.string.admin_identity_refusal_reason_placeholder))
                    },
                    minLines = 2,
                    maxLines = 4,
                    isError = showError,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.errorBorder,
                        unfocusedBorderColor = colors.recapDivider,
                        errorBorderColor = colors.errorBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_id_refusal_reason_input")
                )

                if (showError) {
                    Text(
                        text = stringResource(R.string.admin_identity_refusal_error_empty),
                        color = colors.errorText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("admin_id_refusal_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = reasonText.trim()
                    if (clean.length < 2) {
                        showError = true
                    } else {
                        onConfirmRefusal(clean)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorBorder,
                    contentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_id_refusal_confirm_button")
            ) {
                Text(
                    text = stringResource(R.string.admin_identity_refusal_confirm_cta),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_id_refusal_cancel_button")
            ) {
                Text(stringResource(R.string.delete_cancel_cta), color = colors.cardSubtitle)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 520.dp)
            .testTag("admin_id_refusal_dialog")
    )
}
