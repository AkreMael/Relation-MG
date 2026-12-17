package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DEFAULT_PAYMENT_REFUSAL_REASONS
import com.example.data.DEFAULT_REFUSAL_REASONS
import com.example.data.ModerationStatus
import com.example.data.formatAmountWithCfa
import com.example.ui.theme.LocalRelationColors

@Composable
fun ModerationStatusBadge(
    status: ModerationStatus,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val (bgColor, contentColor, icon) = when (status) {
        ModerationStatus.EN_ATTENTE_PAIEMENT -> Triple(
            colors.pendingAmberBg,
            colors.pendingAmberText,
            Icons.Rounded.Payments
        )
        ModerationStatus.EN_ATTENTE_VALIDATION -> Triple(
            colors.pendingAmberBg,
            colors.pendingAmberText,
            Icons.Rounded.HourglassTop
        )
        ModerationStatus.ACCEPTEE -> Triple(
            colors.greenPrimary.copy(alpha = 0.14f),
            colors.greenDark,
            Icons.Rounded.CheckCircle
        )
        ModerationStatus.REFUSEE -> Triple(
            colors.refusalRedBg,
            colors.errorText,
            Icons.Rounded.ErrorOutline
        )
    }
    val label = when (status) {
        ModerationStatus.EN_ATTENTE_PAIEMENT -> stringResource(R.string.moderation_status_pending_payment)
        ModerationStatus.EN_ATTENTE_VALIDATION -> stringResource(R.string.moderation_status_pending_validation)
        ModerationStatus.ACCEPTEE -> stringResource(R.string.moderation_status_accepted)
        ModerationStatus.REFUSEE -> stringResource(R.string.moderation_status_rejected)
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = contentColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AdminRefusalDialog(
    targetTitle: String,
    ownerName: String,
    onDismiss: () -> Unit,
    onSubmitRefusal: (reason: String, message: String) -> Unit
) {
    val colors = LocalRelationColors.current
    var reasonText by remember { mutableStateOf(DEFAULT_REFUSAL_REASONS.first()) }
    var messageText by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        ),
        containerColor = colors.pureWhite,
        titleContentColor = colors.inkBlack,
        textContentColor = colors.inkBlack,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.moderation_refusal_dialog_title),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = colors.errorText
                )
                if (targetTitle.isNotBlank() || ownerName.isNotBlank()) {
                    Text(
                        text = listOf(ownerName.trim(), targetTitle.trim())
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.boutiqueBlue,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.moderation_refusal_dialog_subtitle),
                    color = colors.cardSubtitle,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DEFAULT_REFUSAL_REASONS.forEachIndexed { idx, preset ->
                        val selected = reasonText.trim() == preset
                        FilterChip(
                            selected = selected,
                            onClick = {
                                reasonText = preset
                                showError = false
                            },
                            label = {
                                Text(
                                    text = preset,
                                    fontSize = 11.5.sp,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.errorBorder,
                                selectedLabelColor = colors.pureWhite
                            ),
                            modifier = Modifier.testTag("refusal_preset_chip_$idx")
                        )
                    }
                }

                OutlinedTextField(
                    value = reasonText,
                    onValueChange = {
                        reasonText = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.moderation_refusal_reason_label)) },
                    placeholder = {
                        Text(
                            stringResource(R.string.moderation_refusal_reason_placeholder),
                            fontSize = 12.5.sp
                        )
                    },
                    trailingIcon = {
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.moderation_refusal_reason_label),
                            testTag = "moderation_refusal_reason_audio_icon"
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.errorBorder,
                        unfocusedBorderColor = colors.recapDivider
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("moderation_refusal_reason_input")
                )

                OutlinedTextField(
                    value = messageText,
                    onValueChange = {
                        messageText = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.moderation_refusal_message_label)) },
                    placeholder = {
                        Text(
                            stringResource(R.string.moderation_refusal_message_placeholder),
                            fontSize = 12.5.sp
                        )
                    },
                    trailingIcon = {
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.moderation_refusal_message_label),
                            testTag = "moderation_refusal_message_audio_icon"
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    isError = showError && messageText.trim().isEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.errorBorder,
                        unfocusedBorderColor = colors.recapDivider,
                        errorBorderColor = colors.errorBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("moderation_refusal_message_input")
                )

                if (showError) {
                    Text(
                        text = stringResource(R.string.moderation_refusal_error_empty),
                        color = colors.errorText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanReason = reasonText.trim()
                    val cleanMsg = messageText.trim()
                    if (cleanReason.isEmpty() || cleanMsg.isEmpty()) {
                        showError = true
                    } else {
                        onSubmitRefusal(cleanReason, cleanMsg)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorBorder,
                    contentColor = colors.pureWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("moderation_refusal_send_button")
            ) {
                Text(
                    text = stringResource(R.string.moderation_refusal_send_cta),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("moderation_refusal_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.apercu_delete_cancel),
                    color = colors.cardSubtitle,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .testTag("admin_refusal_dialog")
    )
}

@Composable
fun UserModerationStatusCard(
    title: String,
    subtitle: String,
    moderationStatus: ModerationStatus,
    rejectionReason: String,
    rejectionMessage: String,
    retryButtonLabel: String = stringResource(R.string.user_refusal_retry_cta),
    onRetryClick: (() -> Unit)? = null,
    onPayClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val isRejected = moderationStatus == ModerationStatus.REFUSEE
    val cardBg = when (moderationStatus) {
        ModerationStatus.REFUSEE -> colors.refusalRedBg
        ModerationStatus.EN_ATTENTE_VALIDATION,
        ModerationStatus.EN_ATTENTE_PAIEMENT -> colors.pendingAmberBg
        ModerationStatus.ACCEPTEE -> colors.pureWhite
    }
    val borderColor = when (moderationStatus) {
        ModerationStatus.REFUSEE -> colors.errorBorder
        ModerationStatus.EN_ATTENTE_VALIDATION,
        ModerationStatus.EN_ATTENTE_PAIEMENT -> colors.brandOrange
        ModerationStatus.ACCEPTEE -> colors.greenPrimary.copy(alpha = 0.45f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.pureWhite,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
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
                    text = title,
                    color = colors.inkBlack,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ModerationStatusBadge(status = moderationStatus)
                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("${testTagPrefix}_delete_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(
                                if (isRejected) R.string.cd_delete_refused_item else R.string.cd_delete_item
                            ),
                            tint = colors.errorBorder,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = colors.cardSubtitle,
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isRejected) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cardBg,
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
                            fontSize = 13.sp
                        )
                        if (rejectionReason.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.user_refusal_reason_prefix, rejectionReason),
                                color = colors.inkBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                        if (rejectionMessage.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.user_refusal_message_prefix, rejectionMessage),
                                color = colors.inkBlack,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            } else if (moderationStatus == ModerationStatus.EN_ATTENTE_VALIDATION) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.user_pending_validation_desc),
                        color = colors.pendingAmberText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (onPayClick != null && moderationStatus == ModerationStatus.EN_ATTENTE_PAIEMENT) {
                Button(
                    onClick = onPayClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandOrange,
                        contentColor = colors.pureWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_pay_button")
                ) {
                    Text(
                        text = "Finaliser le paiement (150 F CFA)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (isRejected && onRetryClick != null) {
                Button(
                    onClick = onRetryClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandOrange,
                        contentColor = colors.pureWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = retryButtonLabel,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onDeleteClick != null) {
                OutlinedButton(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                    border = BorderStroke(1.dp, colors.errorBorder.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("${testTagPrefix}_delete_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.apercu_delete_confirm), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ResubmitBanner(
    onCancelClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.pendingAmberBg,
        border = BorderStroke(1.5.dp, colors.brandOrange),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("resubmit_banner")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colors.pendingAmberText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.resubmit_banner_title),
                    color = colors.pendingAmberText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = colors.pendingAmberText,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = stringResource(R.string.resubmit_banner_desc),
                color = colors.inkBlack,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
            if (onCancelClick != null) {
                Spacer(modifier = Modifier.height(2.dp))
                TextButton(
                    onClick = onCancelClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("resubmit_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.resubmit_cancel_cta),
                        color = colors.errorText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = stringResource(R.string.delete_confirm_cta),
    cancelLabel: String = stringResource(R.string.delete_cancel_cta),
    dialogTag: String = "confirm_delete_dialog",
    confirmTag: String = "confirm_delete_button",
    cancelTag: String = "cancel_delete_button"
) {
    val colors = LocalRelationColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.pureWhite,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                color = colors.inkBlack
            )
        },
        text = {
            Text(
                text = message,
                color = colors.cardSubtitle,
                fontSize = 14.sp,
                lineHeight = 20.sp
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
                    .testTag(confirmTag)
            ) {
                Text(text = confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(cancelTag)
            ) {
                Text(text = cancelLabel, color = colors.inkBlack)
            }
        },
        modifier = Modifier.testTag(dialogTag)
    )
}

@Composable
fun AdminPaymentRefusalDialog(
    targetTitle: String,
    amountCfa: Long,
    initialReason: String = DEFAULT_PAYMENT_REFUSAL_REASONS.first(),
    onDismiss: () -> Unit,
    onSubmitRefusal: (String) -> Unit
) {
    val colors = LocalRelationColors.current
    var reasonText by remember(targetTitle, amountCfa) { mutableStateOf(initialReason) }
    var showError by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!isSubmitting) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = colors.pureWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = colors.errorBorder
                )
                Column {
                    Text(
                        text = stringResource(R.string.admin_payment_refuse_dialog_title),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.errorText,
                        fontSize = 17.sp
                    )
                    Text(
                        text = buildString {
                            append(targetTitle.ifBlank { "Dossier" })
                            if (amountCfa > 0L) {
                                append(" · ")
                                append(formatAmountWithCfa(amountCfa.toString()))
                            }
                        },
                        color = colors.cardSubtitle,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.admin_payment_refuse_dialog_subtitle),
                    color = colors.cardSubtitle,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DEFAULT_PAYMENT_REFUSAL_REASONS.forEachIndexed { idx, preset ->
                        val selected = reasonText.trim() == preset
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (!isSubmitting) {
                                    reasonText = preset
                                    showError = false
                                }
                            },
                            label = {
                                Text(
                                    text = preset,
                                    fontSize = 11.5.sp,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.errorBorder,
                                selectedLabelColor = colors.pureWhite
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("payment_refusal_preset_chip_$idx")
                        )
                    }
                }

                OutlinedTextField(
                    value = reasonText,
                    onValueChange = {
                        if (!isSubmitting) {
                            reasonText = it
                            showError = false
                        }
                    },
                    label = { Text(stringResource(R.string.admin_payment_refuse_reason_label)) },
                    placeholder = {
                        Text(
                            stringResource(R.string.admin_payment_refuse_reason_placeholder),
                            fontSize = 12.5.sp
                        )
                    },
                    enabled = !isSubmitting,
                    minLines = 2,
                    maxLines = 4,
                    isError = showError,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.errorBorder,
                        unfocusedBorderColor = colors.recapDivider,
                        errorBorderColor = colors.errorBorder,
                        focusedTextColor = colors.inkBlack,
                        unfocusedTextColor = colors.inkBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_payment_refuse_reason_input")
                )

                if (showError) {
                    Text(
                        text = stringResource(R.string.admin_payment_refuse_error_empty),
                        color = colors.errorText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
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
                    } else if (!isSubmitting) {
                        isSubmitting = true
                        onSubmitRefusal(clean)
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorBorder,
                    contentColor = colors.pureWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_payment_refuse_confirm_button")
            ) {
                Text(
                    text = stringResource(R.string.admin_payment_refuse_confirm_cta),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = { if (!isSubmitting) onDismiss() },
                enabled = !isSubmitting,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_payment_refuse_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.apercu_delete_cancel),
                    color = colors.cardSubtitle,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .testTag("admin_payment_refusal_dialog")
    )
}

