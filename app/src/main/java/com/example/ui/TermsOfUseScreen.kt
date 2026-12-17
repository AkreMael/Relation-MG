package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.theme.LocalRelationColors
import kotlinx.coroutines.flow.collectLatest

@Composable
fun TermsOfUseScreen(
    isSubmitting: Boolean = false,
    onAcceptAndContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val scrollState = rememberScrollState()
    var hasReachedBottom by rememberSaveable { mutableStateOf(false) }
    var isAcceptedChecked by rememberSaveable { mutableStateOf(false) }

    val bottomTolerancePx = with(LocalDensity.current) { 36.dp.roundToPx() }

    // Block back navigation while CGU consent has not been completed
    BackHandler(enabled = true) { }

    LaunchedEffect(scrollState, bottomTolerancePx) {
        snapshotFlow {
            val max = scrollState.maxValue
            max != Int.MAX_VALUE && scrollState.value >= (max - bottomTolerancePx).coerceAtLeast(0)
        }.collectLatest { atBottom ->
            if (atBottom && !hasReachedBottom) {
                hasReachedBottom = true
            }
        }
    }

    val sections = listOf(
        R.string.cgu_section_1_title to R.string.cgu_section_1_body,
        R.string.cgu_section_2_title to R.string.cgu_section_2_body,
        R.string.cgu_section_3_title to R.string.cgu_section_3_body,
        R.string.cgu_section_4_title to R.string.cgu_section_4_body
    )

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.24f,
        bottomBackdropOverlayBottomAlpha = 0.28f,
        bottomBackdropHeightFraction = 0.46f,
        bottomBackdropTag = "cgu_orange_bottom_backdrop",
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM,
        modifier = modifier
            .fillMaxSize()
            .testTag("cgu_blocking_screen")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) {
                // Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.8.dp, colors.pureWhite),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.logo_relation_mg),
                                contentDescription = stringResource(R.string.cd_relation_mg_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.pureWhite.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.35f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.cgu_badge),
                                    color = colors.pureWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.cgu_title),
                        color = colors.pureWhite,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp,
                            lineHeight = 28.sp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cgu_title_text")
                    )

                    Text(
                        text = stringResource(R.string.cgu_subtitle),
                        color = Color(0xFF93C5FD),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 19.sp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cgu_subtitle_text")
                    )
                }

                // Scrollable Legal Text Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pureWhite,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.2.dp, colors.pureWhite.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(horizontal = 18.dp, vertical = 18.dp)
                                .testTag("cgu_scroll_container")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.boutiqueBlue.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, colors.boutiqueBlue.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.cgu_intro),
                                    color = colors.inkBlack,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    ),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            sections.forEachIndexed { index, (titleRes, bodyRes) ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(titleRes),
                                        color = colors.boutiqueNavy,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.5.sp,
                                            lineHeight = 21.sp
                                        )
                                    )
                                    Text(
                                        text = stringResource(bodyRes),
                                        color = colors.inkBlack,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            lineHeight = 21.5.sp
                                        )
                                    )
                                    if (index < sections.lastIndex) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        HorizontalDivider(color = colors.recapDivider.copy(alpha = 0.65f))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.cgu_end_marker),
                                color = colors.cardSubtitle,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                                .testTag("cgu_bottom_sentinel")
                            )
                        }

                        // Subtle bottom fade + scroll prompt while user hasn't reached bottom yet
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !hasReachedBottom,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            Box(
                                contentAlignment = Alignment.BottomCenter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                colors.pureWhite.copy(alpha = 0f),
                                                colors.pureWhite.copy(alpha = 0.92f),
                                                colors.pureWhite
                                            )
                                        )
                                    )
                                    .padding(top = 20.dp, bottom = 10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.brandOrange,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.testTag("cgu_scroll_hint_pill")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = colors.pureWhite,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.cgu_scroll_hint),
                                            color = colors.pureWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Read completion status pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasReachedBottom) {
                        colors.greenPrimary.copy(alpha = 0.22f)
                    } else {
                        colors.pureWhite.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasReachedBottom) {
                            colors.greenHighlight.copy(alpha = 0.7f)
                        } else {
                            colors.pureWhite.copy(alpha = 0.30f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cgu_scroll_status_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasReachedBottom) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.VerifiedUser
                            },
                            contentDescription = null,
                            tint = if (hasReachedBottom) colors.greenHighlight else colors.pureWhite,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = stringResource(
                                if (hasReachedBottom) {
                                    R.string.cgu_scroll_unlocked_banner
                                } else {
                                    R.string.cgu_scroll_locked_banner
                                }
                            ),
                            color = colors.pureWhite,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Mandatory Manual Checkbox (disabled until scrolled to bottom, never pre-checked)
                val checkboxEnabled = hasReachedBottom && !isSubmitting
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.pureWhite,
                    border = BorderStroke(
                        width = if (isAcceptedChecked) 1.6.dp else 1.dp,
                        color = when {
                            isAcceptedChecked -> colors.greenPrimary
                            hasReachedBottom -> colors.fieldBorderDefault
                            else -> colors.recapDivider
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (hasReachedBottom) 1f else 0.58f)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("cgu_accept_checkbox_row")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Checkbox(
                            checked = isAcceptedChecked,
                            onCheckedChange = { checked ->
                                if (checkboxEnabled) {
                                    isAcceptedChecked = checked
                                }
                            },
                            enabled = checkboxEnabled,
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.greenDark,
                                uncheckedColor = colors.inkBlack,
                                checkmarkColor = colors.pureWhite,
                                disabledUncheckedColor = colors.validatedGray,
                                disabledCheckedColor = colors.validatedGray
                            ),
                            modifier = Modifier.testTag("cgu_accept_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.cgu_checkbox_label),
                            color = if (hasReachedBottom) colors.inkBlack else colors.cardSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 18.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = checkboxEnabled) {
                                    isAcceptedChecked = !isAcceptedChecked
                                }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.cgu_checkbox_label),
                            testTag = "cgu_checkbox_audio"
                        )
                    }
                }

                // Primary Action Button (disabled & greyed out until scrolled + checked)
                val canContinue = hasReachedBottom && isAcceptedChecked && !isSubmitting
                Button(
                    onClick = onAcceptAndContinue,
                    enabled = canContinue,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenDark,
                        contentColor = colors.pureWhite,
                        disabledContainerColor = colors.validatedGray.copy(alpha = 0.52f),
                        disabledContentColor = colors.pureWhite.copy(alpha = 0.72f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 2.dp,
                        disabledElevation = 0.dp
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cgu_accept_continue_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            strokeWidth = 2.4.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.cgu_accept_cta),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}
