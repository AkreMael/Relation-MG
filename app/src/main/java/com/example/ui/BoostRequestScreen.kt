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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BoostDurationOption
import com.example.data.BoostRequestDoc
import com.example.data.BoostRequestStatus
import com.example.data.ImageCompressionHelper
import com.example.data.formatAmountWithCfa
import com.example.data.isValidMandatoryBoostFinalUrl
import com.example.ui.components.BackPillButton
import com.example.ui.components.BoostPlatformLogo
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.appWhiteOutlinedTextFieldColors
import com.example.ui.theme.LocalRelationColors
import kotlin.math.roundToInt

@Composable
fun BoostRequestFormScreen(
    formState: BoostRequestFormState,
    accountPhone: String,
    onBack: () -> Unit,
    onSelectDuration: (BoostDurationOption) -> Unit,
    onSelectContactSource: (BoostContactSource) -> Unit,
    onCustomContactChange: (String) -> Unit,
    onWebsiteUrlChange: (String) -> Unit,
    onPickVideoClick: () -> Unit,
    onRemoveVideoClick: () -> Unit,
    onSubmitForRecapClick: () -> Unit,
    onDismissRecapDialog: () -> Unit,
    onConfirmRecapAndProceedToPayment: () -> Unit
) {
    val colors = LocalRelationColors.current
    val payload = formState.payload
    val scrollState = rememberScrollState()
    val previewBmp = remember(payload?.firstImageBase64) {
        val raw = payload?.firstImageBase64.orEmpty()
        if (raw.isNotBlank()) ImageCompressionHelper.decodeBase64ToBitmap(raw)?.asImageBitmap() else null
    }
    val effectiveMyNumber = remember(accountPhone, payload?.phone) {
        accountPhone.trim().ifBlank { payload?.phone.orEmpty().trim() }
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.32f,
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
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 44.dp)
                .testTag("boost_request_form_screen")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BackPillButton(onClick = onBack)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.boost_form_screen_title),
                        color = colors.pureWhite,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BoostPlatformLogo(
                            platform = formState.selectedPlatform,
                            size = 20.dp,
                            contentDescription = formState.selectedPlatform.displayLabel
                        )
                        Text(
                            text = stringResource(
                                R.string.boost_form_platform_badge,
                                formState.selectedPlatform.displayLabel
                            ),
                            color = colors.brandOrange,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (payload == null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.pureWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Aucune publication sélectionnée.",
                            color = colors.inkBlack,
                            fontWeight = FontWeight.SemiBold
                        )
                        Button(onClick = onBack) {
                            Text(stringResource(R.string.btn_back))
                        }
                    }
                }
            } else {
                if (!formState.editingRejectedBoostId.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.refusalRedBg,
                        border = BorderStroke(1.2.dp, colors.errorBorder.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("boost_form_rejected_banner")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.boost_form_rejected_banner_title),
                                color = colors.errorText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = stringResource(R.string.boost_form_rejected_banner_desc),
                                color = colors.inkBlack,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            )
                            if (formState.rejectionReasonBanner.isNotBlank()) {
                                Text(
                                    text = stringResource(
                                        R.string.payment_invalid_reason_format,
                                        formState.rejectionReasonBanner
                                    ),
                                    color = colors.errorText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // 1. Pre-populated Publication Recap Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pureWhite,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boost_form_publication_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = colors.brandOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.boost_form_publication_recap_title),
                                color = colors.boutiqueNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (previewBmp != null) {
                                Image(
                                    bitmap = previewBmp,
                                    contentDescription = payload.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(82.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = payload.title,
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOf(payload.categoryLabel, payload.priceText, payload.location)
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
                                if (payload.description.isNotBlank()) {
                                    Text(
                                        text = payload.description,
                                        color = colors.cardSubtitle,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (payload.details.isNotEmpty()) {
                            HorizontalDivider(color = colors.recapDivider)
                            payload.details.take(4).forEach { (k, v) ->
                                if (v.isNotBlank()) {
                                    Text(
                                        text = if (k.isNotBlank()) "$k : $v" else v,
                                        color = colors.inkBlack,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Interactive Duration & Tariff Slider (Capped at 1 mois / 1 500 F CFA)
                val durationOptions = BoostDurationOption.entries
                val selectedIndex = durationOptions.indexOf(formState.selectedDuration)
                    .coerceIn(0, durationOptions.lastIndex)
                val formattedSelectedPrice = formatAmountWithCfa(formState.priceCfa.toString())

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pureWhite,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.boost_form_duration_title),
                                color = colors.boutiqueNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.searchBarBg
                            ) {
                                Text(
                                    text = stringResource(R.string.boost_form_duration_max_hint),
                                    color = colors.cardSubtitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.boost_form_slider_hint),
                            color = colors.cardSubtitle,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.brandOrange.copy(alpha = 0.10f),
                            border = BorderStroke(1.2.dp, colors.brandOrange.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = colors.brandOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = formState.selectedDuration.shortLabel,
                                        color = colors.inkBlack,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        modifier = Modifier.testTag("boost_duration_selected_label")
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.brandOrange
                                ) {
                                    Text(
                                        text = formattedSelectedPrice,
                                        color = colors.pureWhite,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("boost_duration_selected_price")
                                    )
                                }
                            }
                        }

                        Slider(
                            value = selectedIndex.toFloat(),
                            onValueChange = { rawValue ->
                                val idx = rawValue.roundToInt().coerceIn(0, durationOptions.lastIndex)
                                val nextOption = BoostDurationOption.fromIndex(idx)
                                if (nextOption != formState.selectedDuration) {
                                    onSelectDuration(nextOption)
                                }
                            },
                            valueRange = 0f..durationOptions.lastIndex.toFloat(),
                            steps = (durationOptions.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.brandOrange,
                                activeTrackColor = colors.brandOrange,
                                inactiveTrackColor = colors.brandOrange.copy(alpha = 0.22f),
                                activeTickColor = colors.pureWhite,
                                inactiveTickColor = colors.brandOrange
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("boost_duration_slider")
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            durationOptions.forEach { option ->
                                val isSelected = formState.selectedDuration == option
                                val shortStopTitle = when (option) {
                                    BoostDurationOption.THREE_DAYS -> "3 jours"
                                    BoostDurationOption.ONE_WEEK -> "1 sem."
                                    BoostDurationOption.TWO_WEEKS -> "2 sem."
                                    BoostDurationOption.ONE_MONTH -> "1 mois"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) colors.brandOrange else colors.searchBarBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) colors.brandOrange else colors.chatInputBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectDuration(option) }
                                        .testTag("boost_duration_${option.firestoreValue}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = shortStopTitle,
                                            color = if (isSelected) colors.pureWhite else colors.inkBlack,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.5.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = formatAmountWithCfa(option.priceCfa.toString()),
                                            color = if (isSelected) colors.pureWhite else colors.cardSubtitle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Optional Video Picker
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pureWhite,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = colors.boutiqueBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.boost_form_video_title),
                                color = colors.boutiqueNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            )
                        }
                        Text(
                            text = stringResource(R.string.boost_form_video_hint),
                            color = colors.cardSubtitle,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        if (formState.isReadingVideo) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.boutiqueBlue,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.admin_boosts_video_loading),
                                    color = colors.inkBlack,
                                    fontSize = 13.sp
                                )
                            }
                        } else if (formState.hasVideoAttached) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.greenPrimary.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.greenPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formState.videoFileName,
                                            color = colors.inkBlack,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sizeKo = (formState.videoSizeBytes / 1024L).coerceAtLeast(1L)
                                        Text(
                                            text = if (formState.keepExistingVideo && formState.videoBase64.isBlank()) {
                                                "$sizeKo Ko · ${stringResource(R.string.boost_form_video_kept_hint)}"
                                            } else {
                                                "$sizeKo Ko"
                                            },
                                            color = colors.cardSubtitle,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = onPickVideoClick,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("boost_change_video_button")
                                ) {
                                    Text(stringResource(R.string.boost_form_video_change_cta), fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onRemoveVideoClick,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.errorText.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("boost_remove_video_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.boost_form_video_remove_cta),
                                        tint = colors.errorText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.boost_form_video_remove_cta),
                                        color = colors.errorText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = onPickVideoClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("boost_pick_video_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.boost_form_video_pick_cta),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Mandatory Contact Phone + Optional Website Link
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pureWhite,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = colors.greenPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.boost_form_contact_title),
                                color = colors.boutiqueNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (formState.contactSource == BoostContactSource.MY_NUMBER) {
                                colors.greenPrimary.copy(alpha = 0.08f)
                            } else {
                                colors.searchBarBg
                            },
                            border = BorderStroke(
                                width = if (formState.contactSource == BoostContactSource.MY_NUMBER) 1.5.dp else 1.dp,
                                color = if (formState.contactSource == BoostContactSource.MY_NUMBER) {
                                    colors.greenPrimary
                                } else {
                                    colors.chatInputBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectContactSource(BoostContactSource.MY_NUMBER) }
                                .testTag("boost_contact_my_number")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                RadioButton(
                                    selected = formState.contactSource == BoostContactSource.MY_NUMBER,
                                    onClick = { onSelectContactSource(BoostContactSource.MY_NUMBER) },
                                    colors = RadioButtonDefaults.colors(selectedColor = colors.greenPrimary)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.boost_form_contact_my_number),
                                        color = colors.inkBlack,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = effectiveMyNumber.ifBlank {
                                            stringResource(R.string.worker_relative_whatsapp_no_account_number)
                                        },
                                        color = colors.cardSubtitle,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (formState.contactSource == BoostContactSource.OTHER_NUMBER) {
                                colors.greenPrimary.copy(alpha = 0.08f)
                            } else {
                                colors.searchBarBg
                            },
                            border = BorderStroke(
                                width = if (formState.contactSource == BoostContactSource.OTHER_NUMBER) 1.5.dp else 1.dp,
                                color = if (formState.contactSource == BoostContactSource.OTHER_NUMBER) {
                                    colors.greenPrimary
                                } else {
                                    colors.chatInputBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectContactSource(BoostContactSource.OTHER_NUMBER) }
                                .testTag("boost_contact_other_number")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                RadioButton(
                                    selected = formState.contactSource == BoostContactSource.OTHER_NUMBER,
                                    onClick = { onSelectContactSource(BoostContactSource.OTHER_NUMBER) },
                                    colors = RadioButtonDefaults.colors(selectedColor = colors.greenPrimary)
                                )
                                Text(
                                    text = stringResource(R.string.boost_form_contact_other_number),
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        if (formState.contactSource == BoostContactSource.OTHER_NUMBER) {
                            OutlinedTextField(
                                value = formState.customContactPhone,
                                onValueChange = onCustomContactChange,
                                label = { Text(stringResource(R.string.boost_form_contact_other_number)) },
                                placeholder = { Text(stringResource(R.string.boost_form_contact_other_placeholder)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                colors = appWhiteOutlinedTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("boost_contact_other_input")
                            )
                        }

                        if (formState.contactError != null) {
                            Text(
                                text = formState.contactError,
                                color = colors.errorText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("boost_contact_error_text")
                            )
                        }

                        HorizontalDivider(color = colors.recapDivider, modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = colors.boutiqueBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.boost_form_website_label),
                                color = colors.boutiqueNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                        OutlinedTextField(
                            value = formState.websiteUrl,
                            onValueChange = onWebsiteUrlChange,
                            placeholder = { Text(stringResource(R.string.boost_form_website_placeholder)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            textStyle = TextStyle(color = colors.inkBlack, fontSize = 14.5.sp),
                            colors = appWhiteOutlinedTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            isError = formState.websiteError != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("boost_website_input")
                        )
                        if (formState.websiteError != null) {
                            Text(
                                text = formState.websiteError,
                                color = colors.errorText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("boost_website_error_text")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onSubmitForRecapClick,
                    enabled = !formState.isReadingVideo && !formState.isSubmitting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandOrange,
                        contentColor = colors.pureWhite
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("boost_submit_recap_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.boost_form_submit_cta),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        maxLines = 2
                    )
                }
            }
        }
    }

    if (formState.isRecapDialogVisible && payload != null) {
        val resolvedPhone = formState.resolvedPhone(accountPhone)
        AlertDialog(
            onDismissRequest = onDismissRecapDialog,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            containerColor = colors.pureWhite,
            title = {
                Text(
                    text = stringResource(R.string.boost_recap_dialog_title),
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = stringResource(R.string.boost_recap_dialog_subtitle, formState.priceCfa),
                        color = colors.cardSubtitle,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    HorizontalDivider(color = colors.recapDivider)
                    BoostRecapPair("Publication", payload.title)
                    BoostRecapPair("Plateforme", formState.selectedPlatform.displayLabel)
                    BoostRecapPair("Durée et tarif", stringResource(formState.selectedDuration.labelRes))
                    BoostRecapPair("Contact", resolvedPhone)
                    if (formState.websiteUrl.trim().isNotEmpty()) {
                        BoostRecapPair("Lien site web", formState.websiteUrl.trim())
                    }
                    BoostRecapPair(
                        "Vidéo jointe",
                        if (formState.hasVideoAttached) formState.videoFileName else "Aucune"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmRecapAndProceedToPayment,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("boost_recap_confirm_pay_button")
                ) {
                    Text(
                        text = stringResource(R.string.boost_recap_confirm_cta),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissRecapDialog,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("boost_recap_cancel_button")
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
                .testTag("boost_recap_confirm_dialog")
        )
    }
}

@Composable
private fun BoostRecapPair(label: String, value: String) {
    val colors = LocalRelationColors.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            color = colors.cardSubtitle,
            fontSize = 13.sp,
            modifier = Modifier.weight(0.42f, fill = false)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = colors.inkBlack,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
fun BoostTrackingDialog(
    request: BoostRequestDoc,
    onDismiss: () -> Unit,
    onOpenBoostedUrl: (String) -> Unit
) {
    val colors = LocalRelationColors.current
    val previewBmp = remember(request.mainImageBase64) {
        if (request.mainImageBase64.isNotBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(request.mainImageBase64)?.asImageBitmap()
        } else {
            null
        }
    }
    val (statusLabel, statusBg, statusFg) = when (request.status) {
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
        else -> Triple(
            stringResource(R.string.admin_boosts_status_pending),
            colors.boutiqueBlue.copy(alpha = 0.12f),
            colors.boutiqueBlue
        )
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
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = colors.brandOrange
                )
                Text(
                    text = stringResource(R.string.assistant_boost_tracking_title),
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.5.sp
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
                    shape = CircleShape,
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        color = statusFg,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                if (previewBmp != null || request.publicationTitle.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (previewBmp != null) {
                            Image(
                                bitmap = previewBmp,
                                contentDescription = request.publicationTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = request.publicationTitle,
                                color = colors.inkBlack,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            if (request.publicationCategory.isNotBlank()) {
                                Text(
                                    text = request.publicationCategory,
                                    color = colors.cardSubtitle,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.recapDivider)
                val trackedPlatform = request.resolvedPlatform()
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Plateforme",
                        color = colors.cardSubtitle,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(0.42f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(0.58f)
                    ) {
                        BoostPlatformLogo(
                            platform = trackedPlatform,
                            size = 22.dp,
                            contentDescription = trackedPlatform.displayLabel
                        )
                        Text(
                            text = trackedPlatform.displayLabel,
                            color = colors.inkBlack,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                BoostRecapPair("Durée & Tarif", "${request.durationLabel} (${formatAmountWithCfa(request.priceCfa.toString())})")
                BoostRecapPair("Paiement", "${request.paymentMethod} · ${request.paymentStatus}")
                if (request.contactPhone.isNotBlank()) {
                    BoostRecapPair("Contact", request.contactPhone)
                }
                if (request.websiteUrl.isNotBlank()) {
                    BoostRecapPair("Site web", request.websiteUrl)
                }
                if (request.hasVideo) {
                    BoostRecapPair("Vidéo", request.videoFileName.ifBlank { "Jointe" })
                }

                if (isValidMandatoryBoostFinalUrl(request.boostedPublicationUrl)) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { onOpenBoostedUrl(request.boostedPublicationUrl) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.greenPrimary,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("boost_tracking_open_url_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.assistant_boost_view_link_cta),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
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
            .testTag("boost_tracking_dialog")
    )
}
