package com.example.ui

import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.BoostRequestDoc
import com.example.data.BoostRequestStatus
import com.example.data.ImageCompressionHelper
import com.example.data.PublicationBoostPayload
import com.example.data.copyAdminBoostFullInfoToClipboard
import com.example.data.formatAmountWithCfa
import com.example.data.isValidMandatoryBoostFinalUrl
import com.example.data.openExternalLinkSafely
import com.example.data.saveBoostImageToDevice
import com.example.ui.components.AdminPaymentRefusalDialog
import com.example.ui.components.BoostPlatformLogo
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.appWhiteOutlinedTextFieldColors
import com.example.ui.theme.LocalRelationColors
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminBoostStatusFilter {
    ALL,
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    REJECTED
}

@Composable
private fun BoostPendingGreenDot(
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(colors.greenPrimary)
            .border(1.5.dp, colors.pureWhite, CircleShape)
            .testTag(testTag)
    )
}

@Composable
private fun EmptyBoostAdminCard(message: String) {
    val colors = LocalRelationColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.pureWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = colors.cardSubtitle,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
fun AdminBoostRequestsTab(
    boostRequests: List<BoostRequestDoc>,
    onMarkInProgress: (boostId: String) -> Unit,
    onCompleteWithUrl: (boostId: String, finalUrl: String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteRequest: (boostId: String) -> Unit,
    onPlayVideo: (boostId: String, onFinished: () -> Unit) -> Unit,
    onLaunchPlatform: (PublicationBoostPayload, BoostAdPlatform) -> Unit,
    onRejectPayment: (boostId: String, rejectionReason: String) -> Unit = { _, _ -> }
) {
    val colors = LocalRelationColors.current
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf(AdminBoostStatusFilter.ALL) }
    var requestPendingDelete by remember { mutableStateOf<BoostRequestDoc?>(null) }
    var requestPendingComplete by remember { mutableStateOf<BoostRequestDoc?>(null) }
    var requestPendingRejectPayment by remember { mutableStateOf<BoostRequestDoc?>(null) }
    var requestInspectingDetails by remember { mutableStateOf<BoostRequestDoc?>(null) }
    var requestZoomingImage by remember { mutableStateOf<BoostRequestDoc?>(null) }
    var completionUrlInput by remember { mutableStateOf("") }
    var completionUrlError by remember { mutableStateOf<String?>(null) }
    var isCompletingSubmit by remember { mutableStateOf(false) }
    var loadingVideoBoostId by remember { mutableStateOf<String?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE) }

    val copiedToast = stringResource(R.string.admin_boosts_copied_toast)
    val saveErrorToast = stringResource(R.string.admin_boosts_image_save_error_toast)

    val handleDownloadImage: (BoostRequestDoc) -> Unit = { req ->
        val res = saveBoostImageToDevice(
            context = context,
            rawBase64 = req.mainImageBase64,
            titleHint = req.publicationTitle
        )
        res.fold(
            onSuccess = { location ->
                Toast.makeText(
                    context,
                    context.getString(R.string.admin_boosts_image_saved_toast, location),
                    Toast.LENGTH_LONG
                ).show()
            },
            onFailure = {
                Toast.makeText(context, saveErrorToast, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val handleCopyAllInfo: (BoostRequestDoc) -> Unit = { req ->
        copyAdminBoostFullInfoToClipboard(context, req)
        Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
    }

    val pendingCount = remember(boostRequests) {
        boostRequests.count { it.status == BoostRequestStatus.EN_ATTENTE_ADMIN }
    }
    val inProgressCount = remember(boostRequests) {
        boostRequests.count { it.status == BoostRequestStatus.EN_COURS }
    }
    val completedCount = remember(boostRequests) {
        boostRequests.count { it.status == BoostRequestStatus.TERMINE }
    }
    val rejectedCount = remember(boostRequests) {
        boostRequests.count { it.status == BoostRequestStatus.PAIEMENT_REJETE }
    }

    val filtered = remember(boostRequests, activeFilter) {
        when (activeFilter) {
            AdminBoostStatusFilter.ALL -> boostRequests
            AdminBoostStatusFilter.PENDING -> boostRequests.filter { it.status == BoostRequestStatus.EN_ATTENTE_ADMIN }
            AdminBoostStatusFilter.IN_PROGRESS -> boostRequests.filter { it.status == BoostRequestStatus.EN_COURS }
            AdminBoostStatusFilter.COMPLETED -> boostRequests.filter { it.status == BoostRequestStatus.TERMINE }
            AdminBoostStatusFilter.REJECTED -> boostRequests.filter { it.status == BoostRequestStatus.PAIEMENT_REJETE }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("admin_boosts_tab")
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
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = colors.brandOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.admin_boosts_title),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        modifier = Modifier.testTag("admin_boosts_title")
                    )
                }
                Text(
                    text = stringResource(R.string.admin_boosts_subtitle),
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
                selected = activeFilter == AdminBoostStatusFilter.ALL,
                onClick = { activeFilter = AdminBoostStatusFilter.ALL },
                label = { Text("Toutes (${boostRequests.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.boutiqueBlue,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_boost_filter_all")
            )
            FilterChip(
                selected = activeFilter == AdminBoostStatusFilter.PENDING,
                onClick = { activeFilter = AdminBoostStatusFilter.PENDING },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (pendingCount > 0) {
                            BoostPendingGreenDot(testTag = "admin_boost_filter_pending_dot")
                        }
                        Text("En attente ($pendingCount)")
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.boutiqueBlue,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_boost_filter_pending")
            )
            FilterChip(
                selected = activeFilter == AdminBoostStatusFilter.IN_PROGRESS,
                onClick = { activeFilter = AdminBoostStatusFilter.IN_PROGRESS },
                label = { Text("En cours ($inProgressCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.brandOrange,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_boost_filter_in_progress")
            )
            FilterChip(
                selected = activeFilter == AdminBoostStatusFilter.COMPLETED,
                onClick = { activeFilter = AdminBoostStatusFilter.COMPLETED },
                label = { Text("Terminés ($completedCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.greenPrimary,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_boost_filter_completed")
            )
            FilterChip(
                selected = activeFilter == AdminBoostStatusFilter.REJECTED,
                onClick = { activeFilter = AdminBoostStatusFilter.REJECTED },
                label = { Text("${stringResource(R.string.admin_boosts_filter_rejected)} ($rejectedCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.errorBorder,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_boost_filter_rejected")
            )
        }

        if (filtered.isEmpty()) {
            EmptyBoostAdminCard(stringResource(R.string.admin_boosts_empty))
        } else {
            filtered.forEach { req ->
                val reqId = req.boostId.ifBlank { req.id }
                key(reqId.ifBlank { req.hashCode() }) {
                    AdminBoostRequestCard(
                        req = req,
                        dateFormat = dateFormat,
                        isLoadingVideo = loadingVideoBoostId == reqId,
                        onOpenImageZoom = { requestZoomingImage = req },
                        onDownloadImage = { handleDownloadImage(req) },
                        onOpenFullDetails = { requestInspectingDetails = req },
                        onCopyAllInfo = { handleCopyAllInfo(req) },
                        onOpenWebsite = { url ->
                            openExternalLinkSafely(context, url) {}
                        },
                        onPlayVideoClick = {
                            if (reqId.isNotBlank() && loadingVideoBoostId != reqId) {
                                loadingVideoBoostId = reqId
                                onPlayVideo(reqId) {
                                    if (loadingVideoBoostId == reqId) {
                                        loadingVideoBoostId = null
                                    }
                                }
                            }
                        },
                        onLaunchPlatformClick = {
                            onLaunchPlatform(req.toBoostPayload(), req.resolvedPlatform())
                        },
                        onMarkInProgressClick = {
                            if (reqId.isNotBlank()) {
                                onMarkInProgress(reqId)
                            }
                        },
                        onOpenCompleteDialog = {
                            completionUrlInput = req.boostedPublicationUrl
                            completionUrlError = null
                            isCompletingSubmit = false
                            requestPendingComplete = req
                        },
                        onOpenRejectPaymentDialog = {
                            requestPendingRejectPayment = req
                        },
                        onDeleteClick = {
                            requestPendingDelete = req
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    requestZoomingImage?.let { target ->
        AdminBoostImageZoomDialog(
            req = target,
            onDownloadImage = { handleDownloadImage(target) },
            onDismiss = { requestZoomingImage = null }
        )
    }

    requestInspectingDetails?.let { target ->
        val targetId = target.boostId.ifBlank { target.id }
        AdminBoostDetailDialog(
            req = target,
            dateFormat = dateFormat,
            isLoadingVideo = loadingVideoBoostId == targetId,
            onEnlargeImage = { requestZoomingImage = target },
            onDownloadImage = { handleDownloadImage(target) },
            onCopyAllInfo = { handleCopyAllInfo(target) },
            onOpenWebsite = { url -> openExternalLinkSafely(context, url) {} },
            onPlayVideoClick = {
                if (targetId.isNotBlank() && loadingVideoBoostId != targetId) {
                    loadingVideoBoostId = targetId
                    onPlayVideo(targetId) {
                        if (loadingVideoBoostId == targetId) {
                            loadingVideoBoostId = null
                        }
                    }
                }
            },
            onLaunchPlatformClick = {
                onLaunchPlatform(target.toBoostPayload(), target.resolvedPlatform())
            },
            onDismiss = { requestInspectingDetails = null }
        )
    }

    requestPendingComplete?.let { target ->
        val targetId = target.boostId.ifBlank { target.id }
        val urlErrMsg = stringResource(R.string.admin_boosts_url_error)
        AlertDialog(
            onDismissRequest = {
                if (!isCompletingSubmit) {
                    requestPendingComplete = null
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            containerColor = colors.pureWhite,
            title = {
                Text(
                    text = stringResource(R.string.admin_boosts_complete_dialog_title),
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.admin_boosts_complete_dialog_desc),
                        color = colors.cardSubtitle,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    OutlinedTextField(
                        value = completionUrlInput,
                        onValueChange = {
                            completionUrlInput = it
                            completionUrlError = null
                        },
                        label = { Text(stringResource(R.string.admin_boosts_url_label)) },
                        placeholder = { Text(stringResource(R.string.admin_boosts_url_placeholder)) },
                        singleLine = true,
                        enabled = !isCompletingSubmit,
                        isError = completionUrlError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        textStyle = TextStyle(color = colors.inkBlack, fontSize = 14.5.sp),
                        colors = appWhiteOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_boost_complete_url_input")
                    )
                    if (completionUrlError != null) {
                        Text(
                            text = completionUrlError!!,
                            color = colors.errorText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("admin_boost_complete_url_error")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = completionUrlInput.trim()
                        if (!isValidMandatoryBoostFinalUrl(trimmed)) {
                            completionUrlError = urlErrMsg
                            return@Button
                        }
                        if (!isCompletingSubmit && targetId.isNotBlank()) {
                            isCompletingSubmit = true
                            onCompleteWithUrl(targetId, trimmed) { ok ->
                                isCompletingSubmit = false
                                if (ok) {
                                    requestPendingComplete = null
                                }
                            }
                        }
                    },
                    enabled = !isCompletingSubmit,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_complete_confirm_button")
                ) {
                    if (isCompletingSubmit) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(R.string.admin_boosts_complete_confirm_cta),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!isCompletingSubmit) {
                            requestPendingComplete = null
                        }
                    },
                    enabled = !isCompletingSubmit,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_complete_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.delete_cancel_cta),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("admin_boost_complete_dialog")
        )
    }

    requestPendingRejectPayment?.let { target ->
        val targetId = target.boostId.ifBlank { target.id }
        AdminPaymentRefusalDialog(
            targetTitle = target.publicationTitle.ifBlank { target.resolvedPlatform().displayLabel },
            amountCfa = target.priceCfa,
            onDismiss = { requestPendingRejectPayment = null },
            onSubmitRefusal = { reason ->
                requestPendingRejectPayment = null
                if (targetId.isNotBlank()) {
                    onRejectPayment(targetId, reason)
                }
            }
        )
    }

    requestPendingDelete?.let { target ->
        val targetId = target.boostId.ifBlank { target.id }
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_boosts_delete_title),
            message = stringResource(
                R.string.admin_boosts_delete_message,
                target.publicationTitle.ifBlank { target.resolvedPlatform().displayLabel }
            ),
            onConfirm = {
                requestPendingDelete = null
                if (targetId.isNotBlank()) {
                    onDeleteRequest(targetId)
                }
            },
            onDismiss = { requestPendingDelete = null },
            dialogTag = "admin_boost_delete_dialog",
            confirmTag = "admin_boost_delete_confirm",
            cancelTag = "admin_boost_delete_cancel"
        )
    }
}

@Composable
private fun AdminBoostRequestCard(
    req: BoostRequestDoc,
    dateFormat: SimpleDateFormat,
    isLoadingVideo: Boolean,
    onOpenImageZoom: () -> Unit,
    onDownloadImage: () -> Unit,
    onOpenFullDetails: () -> Unit,
    onCopyAllInfo: () -> Unit,
    onOpenWebsite: (String) -> Unit,
    onPlayVideoClick: () -> Unit,
    onLaunchPlatformClick: () -> Unit,
    onMarkInProgressClick: () -> Unit,
    onOpenCompleteDialog: () -> Unit,
    onOpenRejectPaymentDialog: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = LocalRelationColors.current
    val reqId = req.boostId.ifBlank { req.id }
    val resolvedPlatform = req.resolvedPlatform()
    val previewBmp = remember(req.mainImageBase64) {
        if (req.mainImageBase64.isNotBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(req.mainImageBase64)?.asImageBitmap()
        } else {
            null
        }
    }
    val dateText = remember(req.createdAt, req.updatedAt) {
        val ts = req.createdAt ?: req.updatedAt
        if (ts != null) dateFormat.format(ts.toDate()) else ""
    }
    val (statusLabel, statusBg, statusFg) = when (req.status) {
        BoostRequestStatus.TERMINE -> Triple(
            stringResource(R.string.admin_boosts_status_completed),
            colors.greenPrimary.copy(alpha = 0.14f),
            colors.greenDark
        )
        BoostRequestStatus.EN_COURS -> Triple(
            stringResource(R.string.admin_boosts_status_in_progress),
            colors.brandOrange.copy(alpha = 0.14f),
            colors.brandOrange
        )
        BoostRequestStatus.PAIEMENT_REJETE -> Triple(
            stringResource(R.string.admin_boosts_status_rejected),
            colors.refusalRedBg,
            colors.errorText
        )
        else -> Triple(
            stringResource(R.string.admin_boosts_status_pending),
            colors.boutiqueBlue.copy(alpha = 0.12f),
            colors.boutiqueBlue
        )
    }
    val isPendingAction = req.status == BoostRequestStatus.EN_ATTENTE_ADMIN ||
        req.status == BoostRequestStatus.EN_COURS

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.pureWhite,
        border = if (isPendingAction) {
            BorderStroke(1.4.dp, colors.brandOrange.copy(alpha = 0.55f))
        } else {
            null
        },
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_boost_card_$reqId")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            // Header row: status badge + delete icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isPendingAction) {
                        BoostPendingGreenDot(testTag = "admin_boost_pending_dot_$reqId")
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusFg,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (dateText.isNotEmpty()) {
                        Text(
                            text = dateText,
                            color = colors.cardSubtitle,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_boost_delete_$reqId")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = colors.errorBorder,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // User info banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.searchBarBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = colors.boutiqueNavy,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = buildString {
                            append(req.userName.ifBlank { "Utilisateur RELATION MG" })
                            if (req.userAccountPhone.isNotBlank()) {
                                append(" · Compte : ").append(req.userAccountPhone)
                            }
                        },
                        color = colors.boutiqueNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Publication main photo (clickable to enlarge) + content preview
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (previewBmp != null) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, colors.chatInputBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenImageZoom)
                            .testTag("admin_boost_image_thumb_$reqId")
                    ) {
                        Image(
                            bitmap = previewBmp,
                            contentDescription = stringResource(R.string.cd_boost_enlarge_image),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = CircleShape,
                            color = colors.pureBlack.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = stringResource(R.string.cd_boost_enlarge_image),
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = req.publicationTitle.ifBlank { "Publication" },
                        color = colors.inkBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOf(req.publicationCategory, req.publicationPriceText, req.publicationLocation)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            color = colors.boutiqueBlue,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    }
                    if (req.publicationDescription.isNotBlank()) {
                        Text(
                            text = req.publicationDescription,
                            color = colors.cardSubtitle,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Admin consultation utilities: view full details, copy all info, download image
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                OutlinedButton(
                    onClick = onOpenFullDetails,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.boutiqueBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_open_details_$reqId")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colors.boutiqueBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.admin_boosts_view_details_cta),
                        color = colors.boutiqueBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = onCopyAllInfo,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.greenPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_copy_info_$reqId")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = colors.greenDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.admin_boosts_copy_all_cta),
                        color = colors.greenDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                if (previewBmp != null) {
                    OutlinedButton(
                        onClick = onDownloadImage,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.brandOrange),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("admin_boost_download_image_$reqId")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = colors.brandOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.admin_boosts_download_image_cta),
                            color = colors.brandOrange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (req.publicationDetails.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    req.publicationDetails.take(4).forEach { detail ->
                        if (detail.isNotBlank()) {
                            Text(
                                text = "• $detail",
                                color = colors.inkBlack,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.recapDivider)

            // Campaign options & contact details
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoostPlatformLogo(
                        platform = resolvedPlatform,
                        size = 24.dp,
                        contentDescription = resolvedPlatform.displayLabel
                    )
                    Text(
                        text = "Plateforme : ${resolvedPlatform.displayLabel}",
                        color = colors.inkBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = colors.brandOrange,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${req.durationLabel} · ${formatAmountWithCfa(req.priceCfa.toString())} (${req.paymentMethod} · ${req.paymentStatus})",
                        color = colors.inkBlack,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
                if (req.contactPhone.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = colors.greenPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Contact boostage : ${req.contactPhone}",
                            color = colors.inkBlack,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    }
                }
                if (req.websiteUrl.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenWebsite(req.websiteUrl) }
                            .padding(vertical = 4.dp)
                            .testTag("admin_boost_website_${reqId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = colors.boutiqueBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = req.websiteUrl,
                            color = colors.boutiqueBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isValidMandatoryBoostFinalUrl(req.boostedPublicationUrl)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenWebsite(req.boostedPublicationUrl) }
                            .padding(vertical = 4.dp)
                            .testTag("admin_boost_final_url_${reqId}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = colors.greenDark,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Lien boosté : ${req.boostedPublicationUrl}",
                            color = colors.greenDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (req.hasVideo) {
                OutlinedButton(
                    onClick = onPlayVideoClick,
                    enabled = !isLoadingVideo,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, colors.boutiqueBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_play_video_$reqId")
                ) {
                    if (isLoadingVideo) {
                        CircularProgressIndicator(
                            color = colors.boutiqueBlue,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.admin_boosts_video_loading),
                            color = colors.boutiqueBlue,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = colors.boutiqueBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val vidLabel = if (req.videoFileName.isNotBlank()) {
                            "${stringResource(R.string.admin_boosts_play_video_cta)} · ${req.videoFileName}"
                        } else {
                            stringResource(R.string.admin_boosts_play_video_cta)
                        }
                        Text(
                            text = vidLabel,
                            color = colors.boutiqueBlue,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (req.status == BoostRequestStatus.PAIEMENT_REJETE && req.rejectionReason.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.refusalRedBg,
                    border = BorderStroke(1.dp, colors.errorBorder.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = colors.errorBorder,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.payment_invalid_reason_format, req.rejectionReason),
                            color = colors.errorText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Admin workflow buttons
            OutlinedButton(
                onClick = onLaunchPlatformClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, colors.boutiqueNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_boost_open_platform_$reqId")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = colors.boutiqueNavy,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.admin_boosts_open_platform_cta),
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onMarkInProgressClick,
                    enabled = req.status == BoostRequestStatus.EN_ATTENTE_ADMIN,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandOrange,
                        contentColor = colors.pureWhite,
                        disabledContainerColor = colors.validatedGray,
                        disabledContentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_mark_in_progress_$reqId")
                ) {
                    Text(
                        text = stringResource(R.string.admin_boosts_mark_in_progress_cta),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = onOpenCompleteDialog,
                    enabled = req.status != BoostRequestStatus.PAIEMENT_REJETE,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite,
                        disabledContainerColor = colors.validatedGray,
                        disabledContentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_complete_$reqId")
                ) {
                    Text(
                        text = stringResource(R.string.admin_boosts_complete_cta),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (req.status != BoostRequestStatus.PAIEMENT_REJETE) {
                OutlinedButton(
                    onClick = onOpenRejectPaymentDialog,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                    border = BorderStroke(1.3.dp, colors.errorBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_reject_payment_$reqId")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.errorBorder,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.admin_boosts_reject_payment_cta),
                        color = colors.errorText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminBoostImageZoomDialog(
    req: BoostRequestDoc,
    onDownloadImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRelationColors.current
    val reqId = req.boostId.ifBlank { req.id }
    val bitmap = remember(req.mainImageBase64) {
        if (req.mainImageBase64.isBlank()) null
        else ImageCompressionHelper.decodeBase64ToBitmap(req.mainImageBase64)
    }
    var scale by remember(reqId) { mutableFloatStateOf(1f) }
    var offset by remember(reqId) { mutableStateOf(Offset.Zero) }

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
            window?.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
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
                .testTag("admin_boost_image_zoom_dialog")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = req.publicationTitle.ifBlank { "Image de la publication" },
                        color = colors.pureWhite,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = req.resolvedPlatform().displayLabel,
                        color = colors.brandOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                IconButton(
                    onClick = onDownloadImage,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_boost_zoom_download_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.brandOrange,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.admin_boosts_download_image_cta),
                                tint = colors.pureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_boost_image_zoom_close")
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

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clipToBounds()
                    .background(colors.pureBlack)
                    .pointerInput(reqId) {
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
                        contentDescription = req.publicationTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                            .testTag("admin_boost_image_zoom_view")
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
                        .testTag("admin_boost_image_zoom_out")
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
                        .testTag("admin_boost_image_zoom_reset")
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
                        .testTag("admin_boost_image_zoom_in")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_admin_identity_zoom_in)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onDownloadImage,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandOrange,
                    contentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_boost_zoom_download_cta")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.admin_boosts_download_image_cta),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun AdminBoostDetailDialog(
    req: BoostRequestDoc,
    dateFormat: SimpleDateFormat,
    isLoadingVideo: Boolean,
    onEnlargeImage: () -> Unit,
    onDownloadImage: () -> Unit,
    onCopyAllInfo: () -> Unit,
    onOpenWebsite: (String) -> Unit,
    onPlayVideoClick: () -> Unit,
    onLaunchPlatformClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRelationColors.current
    val resolvedPlatform = req.resolvedPlatform()
    val previewBmp = remember(req.mainImageBase64) {
        if (req.mainImageBase64.isNotBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(req.mainImageBase64)?.asImageBitmap()
        } else {
            null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = colors.pureWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoostPlatformLogo(
                    platform = resolvedPlatform,
                    size = 28.dp,
                    contentDescription = resolvedPlatform.displayLabel
                )
                Text(
                    text = stringResource(R.string.admin_boosts_detail_dialog_title),
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.5.sp,
                    modifier = Modifier.weight(1f)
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
                if (previewBmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, colors.chatInputBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onEnlargeImage)
                            .testTag("admin_boost_detail_image")
                    ) {
                        Image(
                            bitmap = previewBmp,
                            contentDescription = req.publicationTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.pureBlack.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.admin_boosts_image_zoom_hint),
                                    color = colors.pureWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDownloadImage,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.brandOrange),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_boost_detail_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = colors.brandOrange,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.admin_boosts_download_image_cta),
                                color = colors.brandOrange,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                Button(
                    onClick = onCopyAllInfo,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_boost_detail_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.admin_boosts_copy_all_cta),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                HorizontalDivider(color = colors.recapDivider)

                Text(
                    text = req.publicationTitle.ifBlank { "Publication" },
                    color = colors.inkBlack,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )

                AdminDetailPair("Plateforme", resolvedPlatform.displayLabel)
                AdminDetailPair("Durée", req.durationLabel)
                AdminDetailPair("Montant", formatAmountWithCfa(req.priceCfa.toString()))
                AdminDetailPair("Contact boostage", req.contactPhone.ifBlank { "-" })
                AdminDetailPair("Demandeur", req.userName.ifBlank { "Utilisateur RELATION MG" })
                if (req.userAccountPhone.isNotBlank()) {
                    AdminDetailPair("Téléphone du compte", req.userAccountPhone)
                }
                if (req.publicationType.isNotBlank()) {
                    AdminDetailPair("Type", req.publicationType)
                }
                if (req.publicationCategory.isNotBlank()) {
                    AdminDetailPair("Catégorie", req.publicationCategory)
                }
                if (req.publicationPriceText.isNotBlank()) {
                    AdminDetailPair("Prix publication", req.publicationPriceText)
                }
                if (req.publicationLocation.isNotBlank()) {
                    AdminDetailPair("Localisation", req.publicationLocation)
                }
                AdminDetailPair("Paiement", "${req.paymentMethod} · ${req.paymentStatus}")
                if (req.waveReference.isNotBlank()) {
                    AdminDetailPair("Référence", req.waveReference)
                }
                req.createdAt?.let {
                    AdminDetailPair("Date demande", dateFormat.format(it.toDate()))
                }
                AdminDetailPair("Statut", req.status)

                if (req.publicationDescription.isNotBlank()) {
                    HorizontalDivider(color = colors.recapDivider)
                    Text(
                        text = "Description complète",
                        color = colors.boutiqueNavy,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = req.publicationDescription,
                        color = colors.inkBlack,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                val cleanDetails = req.publicationDetails.map { it.trim() }.filter { it.isNotEmpty() }
                if (cleanDetails.isNotEmpty()) {
                    HorizontalDivider(color = colors.recapDivider)
                    Text(
                        text = "Informations supplémentaires",
                        color = colors.boutiqueNavy,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    cleanDetails.forEach { detail ->
                        Text(
                            text = "• $detail",
                            color = colors.inkBlack,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                if (req.websiteUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenWebsite(req.websiteUrl) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = req.websiteUrl,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (req.hasVideo) {
                    val sizeKo = (req.videoSizeBytes / 1024L).coerceAtLeast(1L)
                    OutlinedButton(
                        onClick = onPlayVideoClick,
                        enabled = !isLoadingVideo,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, colors.boutiqueBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("admin_boost_detail_play_video")
                    ) {
                        if (isLoadingVideo) {
                            CircularProgressIndicator(
                                color = colors.boutiqueBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.admin_boosts_video_loading),
                                color = colors.boutiqueBlue,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = colors.boutiqueBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${stringResource(R.string.admin_boosts_play_video_cta)} · ${req.videoFileName.ifBlank { "vidéo" }} ($sizeKo Ko)",
                                color = colors.boutiqueBlue,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onLaunchPlatformClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.admin_boosts_open_platform_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_boost_detail_close_button")
            ) {
                Text(
                    text = stringResource(R.string.apercu_detail_close),
                    color = colors.inkBlack,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 520.dp)
            .testTag("admin_boost_detail_dialog")
    )
}

@Composable
private fun AdminDetailPair(label: String, value: String) {
    val colors = LocalRelationColors.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            color = colors.cardSubtitle,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(0.42f, fill = false)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = colors.inkBlack,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(0.58f)
        )
    }
}
