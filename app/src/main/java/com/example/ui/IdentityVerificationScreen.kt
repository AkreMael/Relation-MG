package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ImageCompressionHelper
import com.example.data.RelationRepository
import com.example.ui.components.BackPillButton
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.theme.LocalRelationColors

enum class IdCardSide {
    RECTO,
    VERSO
}

@Composable
fun IdentityVerificationScreen(
    uiState: FormUiState,
    rectoBase64Draft: String,
    versoBase64Draft: String,
    onRequestCaptureIdSide: (side: IdCardSide, useCamera: Boolean) -> Unit,
    onBack: () -> Unit,
    onSubmit: (docTypes: Set<String>, rectoBase64: String, versoBase64: String, termsAccepted: Boolean) -> Unit,
    onValidationError: (String) -> Unit
) {
    val colors = LocalRelationColors.current

    val docOptions = listOf(
        stringResource(R.string.id_doc_cni),
        stringResource(R.string.id_doc_nationalite),
        stringResource(R.string.id_doc_permis),
        stringResource(R.string.id_doc_extrait)
    )

    var selectedDocs by remember(uiState.idDocTypes) {
        mutableStateOf(uiState.idDocTypes.take(1).toSet())
    }
    var termsAccepted by remember(uiState.idTermsAccepted) {
        mutableStateOf(uiState.idTermsAccepted)
    }
    var pickingSide by remember { mutableStateOf<IdCardSide?>(null) }

    val errSelectDoc = stringResource(R.string.id_err_select_doc)
    val errMissingPhotos = stringResource(R.string.id_err_missing_photos)
    val errAcceptTerms = stringResource(R.string.id_err_accept_terms)

    var hasSubmittedLocally by remember { mutableStateOf(false) }
    var sawSavingStart by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.isSavingProfileAction, uiState.idStatus, uiState.idVerified) {
        if (uiState.isSavingProfileAction) {
            sawSavingStart = true
        } else {
            if (sawSavingStart) {
                sawSavingStart = false
                if (uiState.idStatus != RelationRepository.ID_STATUS_PENDING_VALIDATION) {
                    hasSubmittedLocally = false
                }
            } else if (
                uiState.idVerified ||
                uiState.idStatus == RelationRepository.ID_STATUS_VERIFIED ||
                uiState.idStatus == RelationRepository.ID_STATUS_REJECTED
            ) {
                hasSubmittedLocally = false
            }
        }
    }

    val isPendingValidation = hasSubmittedLocally ||
        uiState.idStatus == RelationRepository.ID_STATUS_PENDING_VALIDATION
    val isVerified = !isPendingValidation &&
        (uiState.idVerified || uiState.idStatus == RelationRepository.ID_STATUS_VERIFIED)
    val isRejected = !isPendingValidation && !isVerified &&
        uiState.idStatus == RelationRepository.ID_STATUS_REJECTED

    Box(
        contentAlignment = if (isPendingValidation || isVerified) Alignment.Center else Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pureWhite)
    ) {
        if (isVerified) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 24.dp)
                    .testTag("id_verified_page")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(colors.greenPrimary.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = stringResource(R.string.cd_id_verified_icon),
                        tint = colors.greenPrimary,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.greenPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.greenPrimary),
                    modifier = Modifier.testTag("id_verified_status_badge")
                ) {
                    Text(
                        text = stringResource(R.string.id_verified_badge),
                        color = colors.greenPrimary,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.id_verified_message),
                    color = colors.inkBlack,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.testTag("id_verified_message_text")
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 320.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("id_verified_close_button")
                ) {
                    Text(
                        text = stringResource(R.string.id_pending_close),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        } else if (isPendingValidation) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 24.dp)
                    .testTag("id_pending_validation_page")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(colors.peachFill.copy(alpha = 0.65f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = stringResource(R.string.cd_id_pending_icon),
                        tint = colors.brandOrange,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.peachFill.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, colors.brandOrange),
                    modifier = Modifier.testTag("id_pending_status_badge")
                ) {
                    Text(
                        text = stringResource(R.string.id_status_pending_validation),
                        color = colors.brandOrange,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.id_pending_processing_message),
                    color = colors.inkBlack,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.testTag("id_pending_processing_text")
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 320.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("id_pending_close_button")
                ) {
                    Text(
                        text = stringResource(R.string.id_pending_close),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BackPillButton(onClick = onBack)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.id_screen_title),
                color = colors.pureBlack,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    letterSpacing = 0.2.sp
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (isRejected) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.errorBorder.copy(alpha = 0.08f),
                    border = BorderStroke(1.5.dp, colors.errorBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("id_rejected_banner")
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
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = colors.errorBorder,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.id_rejected_banner_title),
                                color = colors.errorBorder,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                        if (uiState.idRejectionReason.isNotBlank()) {
                            Text(
                                text = stringResource(
                                    R.string.id_rejected_reason_format,
                                    uiState.idRejectionReason
                                ),
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp
                                ),
                                modifier = Modifier.testTag("id_rejected_reason_text")
                            )
                        }
                        Text(
                            text = stringResource(R.string.id_rejected_resubmit_hint),
                            color = colors.cardSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.id_screen_intro),
                color = colors.inkBlack,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 23.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            val docPromptText = stringResource(R.string.id_doc_select_prompt)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = docPromptText,
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.weight(1f, fill = false)
                )
                SmallWhiteAudioIcon(
                    spokenText = docPromptText,
                    testTag = "id_doc_prompt_audio_icon"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            docOptions.forEachIndexed { idx, label ->
                val isChecked = label in selectedDocs
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            selectedDocs = if (isChecked) emptySet() else setOf(label)
                        }
                        .padding(vertical = 4.dp)
                        .testTag("id_doc_checkbox_$idx")
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            selectedDocs = if (checked) setOf(label) else emptySet()
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.greenPrimary,
                            uncheckedColor = colors.inkBlack,
                            checkmarkColor = colors.pureWhite
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = colors.inkBlack,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    SmallWhiteAudioIcon(
                        spokenText = label,
                        testTag = "id_doc_${idx}_audio_icon"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            IdCardFrameCard(
                side = IdCardSide.RECTO,
                base64Image = rectoBase64Draft,
                placeholderLabel = stringResource(R.string.id_frame_recto_label),
                addedLabel = stringResource(R.string.id_frame_added),
                onClick = { pickingSide = IdCardSide.RECTO },
                modifier = Modifier.testTag("id_recto_frame")
            )

            Spacer(modifier = Modifier.height(14.dp))

            IdCardFrameCard(
                side = IdCardSide.VERSO,
                base64Image = versoBase64Draft,
                placeholderLabel = stringResource(R.string.id_frame_verso_label),
                addedLabel = stringResource(R.string.id_frame_added),
                onClick = { pickingSide = IdCardSide.VERSO },
                modifier = Modifier.testTag("id_verso_frame")
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = stringResource(R.string.id_info_title),
                color = colors.inkBlack,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            listOf(
                R.string.id_info_p1,
                R.string.id_info_p2,
                R.string.id_info_p3,
                R.string.id_info_p4
            ).forEach { strRes ->
                Text(
                    text = stringResource(strRes),
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.id_terms_title),
                color = colors.inkBlack,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { termsAccepted = !termsAccepted }
                    .padding(vertical = 4.dp)
                    .testTag("id_terms_checkbox")
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = { termsAccepted = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.greenPrimary,
                        uncheckedColor = colors.inkBlack,
                        checkmarkColor = colors.pureWhite
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.id_terms_checkbox),
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                SmallWhiteAudioIcon(
                    spokenText = stringResource(R.string.id_terms_checkbox),
                    testTag = "id_terms_audio_icon"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.id_terms_confirm_note),
                color = colors.inkBlack,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp
                )
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    when {
                        selectedDocs.size != 1 -> onValidationError(errSelectDoc)
                        rectoBase64Draft.isBlank() || versoBase64Draft.isBlank() ->
                            onValidationError(errMissingPhotos)
                        !termsAccepted -> onValidationError(errAcceptTerms)
                        else -> {
                            hasSubmittedLocally = true
                            onSubmit(
                                selectedDocs,
                                rectoBase64Draft,
                                versoBase64Draft,
                                true
                            )
                        }
                    }
                },
                enabled = !uiState.isSavingProfileAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.greenPrimary,
                    contentColor = colors.pureWhite
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("id_submit_button")
            ) {
                if (uiState.isSavingProfileAction) {
                    CircularProgressIndicator(
                        color = colors.pureWhite,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = stringResource(
                            if (isRejected) R.string.id_resubmit_cta else R.string.id_submit_cta
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    val activeSide = pickingSide
    if (activeSide != null) {
        AlertDialog(
            onDismissRequest = { pickingSide = null },
            containerColor = colors.pureWhite,
            title = {
                Text(
                    text = stringResource(R.string.id_source_dialog_title),
                    color = colors.inkBlack,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            pickingSide = null
                            onRequestCaptureIdSide(activeSide, true)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brandOrange,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.id_source_camera),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            pickingSide = null
                            onRequestCaptureIdSide(activeSide, false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.id_source_gallery),
                            color = colors.inkBlack,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { pickingSide = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.pin_dialog_cancel), color = colors.cardSubtitle)
                }
            }
        )
    }
}

@Composable
private fun IdCardFrameCard(
    side: IdCardSide,
    base64Image: String,
    placeholderLabel: String,
    addedLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val bitmap = remember(base64Image) {
        if (base64Image.isBlank()) null else ImageCompressionHelper.decodeBase64ToBitmap(base64Image)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.66f)
            .clip(RoundedCornerShape(22.dp))
            .border(BorderStroke(3.dp, colors.pureBlack), RoundedCornerShape(22.dp))
            .background(colors.pureWhite)
            .clickable(onClick = onClick)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = placeholderLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.greenDark.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.pureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = addedLabel,
                        color = colors.pureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        } else {
            IdCardTemplateGraphic(
                side = side,
                strokeColor = colors.pureBlack,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.peachFill.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, colors.brandOrange),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = colors.inkBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = placeholderLabel,
                        color = colors.inkBlack,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun IdCardTemplateGraphic(
    side: IdCardSide,
    strokeColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val thickStroke = (w * 0.018f).coerceAtLeast(3.dp.toPx())
        val thinStroke = (w * 0.008f).coerceAtLeast(1.5.dp.toPx())

        if (side == IdCardSide.RECTO) {
            val circleRadius = minOf(w * 0.175f, h * 0.34f)
            val circleCenter = Offset(x = w * 0.21f, y = h * 0.48f)
            drawCircle(
                color = strokeColor,
                radius = circleRadius,
                center = circleCenter,
                style = Stroke(width = thickStroke)
            )
            val headRadius = circleRadius * 0.34f
            drawCircle(
                color = strokeColor,
                radius = headRadius,
                center = Offset(circleCenter.x, circleCenter.y - circleRadius * 0.22f),
                style = Stroke(width = thickStroke * 0.85f)
            )
            drawArc(
                color = strokeColor,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(
                    circleCenter.x - circleRadius * 0.65f,
                    circleCenter.y + circleRadius * 0.16f
                ),
                size = Size(circleRadius * 1.3f, circleRadius * 1.2f),
                style = Stroke(width = thickStroke * 0.85f, cap = StrokeCap.Round)
            )
        } else {
            val leftStart = w * 0.02f
            val leftEnd = w * 0.44f
            drawLine(
                color = strokeColor,
                start = Offset(leftStart, h * 0.12f),
                end = Offset(leftEnd, h * 0.12f),
                strokeWidth = thinStroke
            )
            drawLine(
                color = strokeColor,
                start = Offset(leftStart, h * 0.50f),
                end = Offset(leftEnd, h * 0.50f),
                strokeWidth = thinStroke
            )
            drawLine(
                color = strokeColor,
                start = Offset(leftStart, h * 0.86f),
                end = Offset(leftEnd, h * 0.86f),
                strokeWidth = thinStroke
            )
        }

        // Right-side ID bars shared across recto & verso
        val rightX = w * 0.47f
        drawLine(
            color = strokeColor,
            start = Offset(rightX, h * 0.16f),
            end = Offset(w * 0.84f, h * 0.16f),
            strokeWidth = thickStroke,
            cap = StrokeCap.Square
        )
        drawLine(
            color = strokeColor,
            start = Offset(rightX, h * 0.25f),
            end = Offset(w * 0.56f, h * 0.25f),
            strokeWidth = thickStroke,
            cap = StrokeCap.Square
        )
        drawLine(
            color = strokeColor,
            start = Offset(rightX, h * 0.34f),
            end = Offset(w * 0.65f, h * 0.34f),
            strokeWidth = thickStroke,
            cap = StrokeCap.Square
        )

        // Bottom MRZ-style dashed equal bars (2 blocks of 3)
        val segWidth = w * 0.055f
        val segGap = w * 0.028f
        val row1Y = h * 0.72f
        val row2Y = h * 0.79f
        val groupStarts = listOf(rightX, w * 0.72f)
        for (groupStart in groupStarts) {
            for (i in 0 until 3) {
                val x1 = groupStart + i * (segWidth + segGap)
                val x2 = x1 + segWidth
                drawLine(
                    color = strokeColor,
                    start = Offset(x1, row1Y),
                    end = Offset(x2, row1Y),
                    strokeWidth = thickStroke * 0.85f
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(x1, row2Y),
                    end = Offset(x2, row2Y),
                    strokeWidth = thickStroke * 0.85f
                )
            }
        }
    }
}
