package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.ImageCompressionHelper
import com.example.data.PublicationBoostPayload
import com.example.data.launchBoostPlatform
import com.example.data.shareBoostCreative
import com.example.ui.theme.LocalRelationColors

data class EditableDescriptionField(
    val key: String,
    val label: String,
    val initialValue: String,
    val minLength: Int = 0,
    val maxLength: Int = 1500,
    val requiredErrorMessage: String? = null,
    val minLines: Int = 3
)

@Composable
fun EditDescriptionSmallIconButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = colors.boutiqueBlue.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, colors.boutiqueBlue.copy(alpha = 0.3f)),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_edit_publication_description),
                    tint = colors.boutiqueBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EditPublicationDescriptionDialog(
    publicationTitle: String,
    fields: List<EditableDescriptionField>,
    onDismiss: () -> Unit,
    onSave: (values: Map<String, String>, onResult: (Boolean) -> Unit) -> Unit
) {
    val colors = LocalRelationColors.current
    val requiredMsg = stringResource(R.string.pub_edit_desc_error_required)
    val maxErrTemplate = stringResource(R.string.pub_edit_desc_error_max)
    val saveFailedMsg = stringResource(R.string.pub_edit_desc_error_format, "réessayez.")
    val fieldKeysSignature = fields.map { it.key }
    val valuesMap = remember(publicationTitle, fieldKeysSignature) {
        mutableStateMapOf<String, String>().apply {
            fields.forEach { put(it.key, it.initialValue) }
        }
    }
    var validationError by remember(publicationTitle, fieldKeysSignature) { mutableStateOf<String?>(null) }
    var isSaving by remember(publicationTitle, fieldKeysSignature) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!isSaving) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = !isSaving
        ),
        containerColor = colors.pureWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = colors.boutiqueBlue
                )
                Text(
                    text = stringResource(R.string.pub_edit_desc_title),
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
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
                if (publicationTitle.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.searchBarBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.cardSubtitle,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = publicationTitle,
                                color = colors.inkBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.boutiqueBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, colors.boutiqueBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.boutiqueBlue,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.pub_edit_desc_notice),
                            color = colors.inkBlack,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                fields.forEach { field ->
                    val currentVal = valuesMap[field.key].orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = currentVal,
                            onValueChange = { updated ->
                                if (!isSaving) {
                                    valuesMap[field.key] = updated.take(field.maxLength)
                                    validationError = null
                                }
                            },
                            enabled = !isSaving,
                            label = { Text(field.label) },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                autoCorrectEnabled = true
                            ),
                            minLines = field.minLines,
                            maxLines = 6,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.boutiqueBlue,
                                unfocusedBorderColor = colors.chatInputBorder,
                                focusedTextColor = colors.inkBlack,
                                unfocusedTextColor = colors.inkBlack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_description_field_${field.key}")
                        )
                        Text(
                            text = "${currentVal.trim().length} / ${field.maxLength}",
                            color = colors.cardSubtitle,
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.End)
                        )
                        FrenchCorrectionSuggestionBar(
                            text = currentVal,
                            onApplyText = { corrected ->
                                if (!isSaving) {
                                    valuesMap[field.key] = corrected.take(field.maxLength)
                                    validationError = null
                                }
                            },
                            enabled = !isSaving,
                            testTagPrefix = "edit_description_${field.key}"
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = colors.errorText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("edit_description_error_text")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSaving) return@Button
                    for (field in fields) {
                        val trimmed = valuesMap[field.key].orEmpty().trim()
                        if (trimmed.length < field.minLength) {
                            validationError = field.requiredErrorMessage ?: requiredMsg
                            return@Button
                        }
                        if (trimmed.length > field.maxLength) {
                            validationError = String.format(maxErrTemplate, field.maxLength)
                            return@Button
                        }
                    }
                    validationError = null
                    isSaving = true
                    onSave(valuesMap.toMap()) { success ->
                        isSaving = false
                        if (success) {
                            onDismiss()
                        } else if (validationError == null) {
                            validationError = saveFailedMsg
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.greenPrimary,
                    contentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("edit_description_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = colors.pureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .size(18.dp)
                            .testTag("edit_description_loading_indicator")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.pub_edit_desc_save),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("edit_description_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.pub_edit_desc_cancel),
                    color = colors.inkBlack,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 460.dp)
            .testTag("edit_publication_description_dialog")
    )
}

@Composable
fun BoostPublicationButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.brandOrange,
            contentColor = colors.pureWhite
        ),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Rounded.Campaign,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.pub_boost_cta),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DiscreetTopBoostButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.CenterEnd
) {
    val colors = LocalRelationColors.current
    Box(
        contentAlignment = alignment,
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(999.dp),
            color = colors.brandOrange.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, colors.brandOrange.copy(alpha = 0.38f)),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(vertical = 4.dp)
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = stringResource(R.string.pub_boost_cta),
                    tint = colors.brandOrange,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.pub_boost_cta),
                    color = colors.brandOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class BoostPlatformUiItem(
    val platform: BoostAdPlatform,
    val titleRes: Int,
    val subtitleRes: Int,
    val accentColor: Color
)

@Composable
fun BoostPublicationDialog(
    payload: PublicationBoostPayload,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit = {},
    onSelectPlatform: ((BoostAdPlatform) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    val context = LocalContext.current
    val previewBmp = remember(payload.firstImageBase64) {
        if (payload.firstImageBase64.isNotBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(payload.firstImageBase64)?.asImageBitmap()
        } else {
            null
        }
    }
    val platforms = remember {
        listOf(
            BoostPlatformUiItem(
                platform = BoostAdPlatform.FACEBOOK,
                titleRes = R.string.pub_boost_platform_facebook,
                subtitleRes = R.string.pub_boost_platform_facebook_sub,
                accentColor = Color(0xFF1877F2)
            ),
            BoostPlatformUiItem(
                platform = BoostAdPlatform.INSTAGRAM,
                titleRes = R.string.pub_boost_platform_instagram,
                subtitleRes = R.string.pub_boost_platform_instagram_sub,
                accentColor = Color(0xFFE1306C)
            ),
            BoostPlatformUiItem(
                platform = BoostAdPlatform.TIKTOK,
                titleRes = R.string.pub_boost_platform_tiktok,
                subtitleRes = R.string.pub_boost_platform_tiktok_sub,
                accentColor = Color(0xFF111827)
            ),
            BoostPlatformUiItem(
                platform = BoostAdPlatform.GOOGLE_ADS,
                titleRes = R.string.pub_boost_platform_google_ads,
                subtitleRes = R.string.pub_boost_platform_google_ads_sub,
                accentColor = Color(0xFF1A73E8)
            ),
            BoostPlatformUiItem(
                platform = BoostAdPlatform.WHATSAPP,
                titleRes = R.string.pub_boost_platform_whatsapp,
                subtitleRes = R.string.pub_boost_platform_whatsapp_sub,
                accentColor = Color(0xFF25D366)
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        ),
        containerColor = colors.pureWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = colors.brandOrange
                )
                Text(
                    text = stringResource(R.string.pub_boost_dialog_title),
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.searchBarBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        if (previewBmp != null) {
                            Image(
                                bitmap = previewBmp,
                                contentDescription = payload.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = payload.title,
                                color = colors.inkBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val metaSummary = listOf(payload.categoryLabel, payload.priceText, payload.location)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            if (metaSummary.isNotBlank()) {
                                Text(
                                    text = metaSummary,
                                    color = colors.cardSubtitle,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(
                        if (onSelectPlatform != null) R.string.pub_boost_dialog_subtitle_form
                        else R.string.pub_boost_dialog_subtitle
                    ),
                    color = colors.inkBlack,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                )

                platforms.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = item.accentColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, item.accentColor.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (onSelectPlatform != null) {
                                    onDismiss()
                                    onSelectPlatform(item.platform)
                                } else {
                                    launchBoostPlatform(
                                        context = context,
                                        payload = payload,
                                        platform = item.platform,
                                        onFeedback = onFeedback
                                    )
                                    onDismiss()
                                }
                            }
                            .testTag(item.platform.testTag)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            BoostPlatformLogo(
                                platform = item.platform,
                                size = 40.dp,
                                contentDescription = stringResource(item.titleRes)
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(item.titleRes),
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = stringResource(item.subtitleRes),
                                    color = colors.cardSubtitle,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = item.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        shareBoostCreative(
                            context = context,
                            payload = payload,
                            onFeedback = onFeedback
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("boost_copy_share_creative_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pub_boost_share_creative_cta),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.peachFill,
                    border = BorderStroke(1.dp, colors.peachBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.brandOrange,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.pub_boost_dialog_disclaimer),
                            color = colors.inkBlack,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("boost_dialog_close_button")
            ) {
                Text(
                    text = stringResource(R.string.apercu_detail_close),
                    color = colors.inkBlack,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 460.dp)
            .testTag("boost_publication_dialog")
    )
}
