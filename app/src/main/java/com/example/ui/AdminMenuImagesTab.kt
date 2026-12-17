package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppMenuImagesUiState
import com.example.data.ImageCompressionHelper
import com.example.data.MenuImageSlot
import com.example.ui.theme.LocalRelationColors

@Composable
fun AdminMenuImagesTab(
    menuImagesState: AppMenuImagesUiState,
    onPickSlotImageUri: (MenuImageSlot, Uri) -> Unit,
    onDiscardSlotDraft: (MenuImageSlot) -> Unit,
    onSaveSlotImage: (MenuImageSlot) -> Unit,
    onResetSlotToDefault: (MenuImageSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    var pendingPickerSlot by remember { mutableStateOf<MenuImageSlot?>(null) }
    var slotPendingReset by remember { mutableStateOf<MenuImageSlot?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetSlot = pendingPickerSlot
        pendingPickerSlot = null
        if (uri != null && targetSlot != null) {
            onPickSlotImageUri(targetSlot, uri)
        }
    }

    val launchPickerForSlot: (MenuImageSlot) -> Unit = { slot ->
        pendingPickerSlot = slot
        imagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("admin_menu_images_tab_root")
    ) {
        // Section Header Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_menu_images_header_card")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.boutiqueBlue.copy(alpha = 0.12f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = colors.boutiqueBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.admin_menu_images_title),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_menu_images_title")
                    )
                }
                Text(
                    text = stringResource(R.string.admin_menu_images_subtitle),
                    color = colors.cardSubtitle,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // 1. IMAGE DE COUVERTURE (3 emplacements)
        AdminMenuSectionContainer(
            title = stringResource(R.string.admin_menu_img_section_1_title),
            subtitle = stringResource(R.string.admin_menu_img_section_1_desc),
            testTag = "admin_menu_section_cover"
        ) {
            MenuImageSlotCard(
                slot = MenuImageSlot.COVER_1,
                titleRes = R.string.admin_menu_img_slot_cover_1,
                menuImagesState = menuImagesState,
                onSelectImageClick = { launchPickerForSlot(MenuImageSlot.COVER_1) },
                onSaveClick = { onSaveSlotImage(MenuImageSlot.COVER_1) },
                onDiscardDraftClick = { onDiscardSlotDraft(MenuImageSlot.COVER_1) },
                onRequestResetClick = { slotPendingReset = MenuImageSlot.COVER_1 }
            )
            MenuImageSlotCard(
                slot = MenuImageSlot.COVER_2,
                titleRes = R.string.admin_menu_img_slot_cover_2,
                menuImagesState = menuImagesState,
                onSelectImageClick = { launchPickerForSlot(MenuImageSlot.COVER_2) },
                onSaveClick = { onSaveSlotImage(MenuImageSlot.COVER_2) },
                onDiscardDraftClick = { onDiscardSlotDraft(MenuImageSlot.COVER_2) },
                onRequestResetClick = { slotPendingReset = MenuImageSlot.COVER_2 }
            )
            MenuImageSlotCard(
                slot = MenuImageSlot.COVER_3,
                titleRes = R.string.admin_menu_img_slot_cover_3,
                menuImagesState = menuImagesState,
                onSelectImageClick = { launchPickerForSlot(MenuImageSlot.COVER_3) },
                onSaveClick = { onSaveSlotImage(MenuImageSlot.COVER_3) },
                onDiscardDraftClick = { onDiscardSlotDraft(MenuImageSlot.COVER_3) },
                onRequestResetClick = { slotPendingReset = MenuImageSlot.COVER_3 }
            )
        }

        // 2. IMAGE DES PRESTATAIRES
        AdminMenuSectionContainer(
            title = stringResource(R.string.admin_menu_img_section_2_title),
            testTag = "admin_menu_section_providers"
        ) {
            MenuImageSlotCard(
                slot = MenuImageSlot.PROVIDERS_BANNER,
                titleRes = R.string.admin_menu_img_slot_providers,
                menuImagesState = menuImagesState,
                onSelectImageClick = { launchPickerForSlot(MenuImageSlot.PROVIDERS_BANNER) },
                onSaveClick = { onSaveSlotImage(MenuImageSlot.PROVIDERS_BANNER) },
                onDiscardDraftClick = { onDiscardSlotDraft(MenuImageSlot.PROVIDERS_BANNER) },
                onRequestResetClick = { slotPendingReset = MenuImageSlot.PROVIDERS_BANNER }
            )
        }

        // 3. OFFRE SPÉCIALE DE MISE EN LIGNE
        AdminMenuSectionContainer(
            title = stringResource(R.string.admin_menu_img_section_3_title),
            testTag = "admin_menu_section_special_offer"
        ) {
            MenuImageSlotCard(
                slot = MenuImageSlot.SPECIAL_OFFER,
                titleRes = R.string.admin_menu_img_slot_special_offer,
                menuImagesState = menuImagesState,
                onSelectImageClick = { launchPickerForSlot(MenuImageSlot.SPECIAL_OFFER) },
                onSaveClick = { onSaveSlotImage(MenuImageSlot.SPECIAL_OFFER) },
                onDiscardDraftClick = { onDiscardSlotDraft(MenuImageSlot.SPECIAL_OFFER) },
                onRequestResetClick = { slotPendingReset = MenuImageSlot.SPECIAL_OFFER }
            )
        }

        // 4. MISE EN LIGNE PROFESSIONNELLE - NOUVELLE ÉTUDE
        AdminMenuSectionContainer(
            title = stringResource(R.string.admin_menu_img_section_4_title),
            testTag = "admin_menu_section_prof_study"
        ) {
            MenuImageSlotCard(
                slot = MenuImageSlot.PROFESSIONAL_STUDY,
                titleRes = R.string.admin_menu_img_slot_prof_study,
                menuImagesState = menuImagesState,
                onSelectImageClick = { launchPickerForSlot(MenuImageSlot.PROFESSIONAL_STUDY) },
                onSaveClick = { onSaveSlotImage(MenuImageSlot.PROFESSIONAL_STUDY) },
                onDiscardDraftClick = { onDiscardSlotDraft(MenuImageSlot.PROFESSIONAL_STUDY) },
                onRequestResetClick = { slotPendingReset = MenuImageSlot.PROFESSIONAL_STUDY }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    val resetTarget = slotPendingReset
    if (resetTarget != null) {
        val slotLabel = stringResource(slotTitleResFor(resetTarget))
        AlertDialog(
            onDismissRequest = { slotPendingReset = null },
            containerColor = colors.pureWhite,
            title = {
                Text(
                    text = stringResource(R.string.admin_menu_img_reset_dialog_title),
                    color = colors.inkBlack,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.admin_menu_img_reset_dialog_message, slotLabel),
                    color = colors.cardSubtitle,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        slotPendingReset = null
                        onResetSlotToDefault(resetTarget)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorBorder,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_menu_img_reset_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.admin_menu_img_reset_confirm),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { slotPendingReset = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.apercu_delete_cancel),
                        color = colors.inkBlack
                    )
                }
            }
        )
    }
}

@Composable
private fun AdminMenuSectionContainer(
    title: String,
    subtitle: String? = null,
    testTag: String,
    content: @Composable () -> Unit
) {
    val colors = LocalRelationColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.pureWhite,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    color = colors.boutiqueNavy,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.cardSubtitle,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
            HorizontalDivider(color = colors.fieldBorderDefault)
            content()
        }
    }
}

@Composable
private fun MenuImageSlotCard(
    slot: MenuImageSlot,
    @StringRes titleRes: Int,
    menuImagesState: AppMenuImagesUiState,
    onSelectImageClick: () -> Unit,
    onSaveClick: () -> Unit,
    onDiscardDraftClick: () -> Unit,
    onRequestResetClick: () -> Unit
) {
    val colors = LocalRelationColors.current
    val draftBase64 = menuImagesState.draftBase64For(slot)
    val savedBase64 = menuImagesState.savedBase64For(slot)
    val displayBase64 = draftBase64 ?: savedBase64
    val isCompressing = menuImagesState.compressingSlot == slot
    val isSaving = menuImagesState.savingSlot == slot
    val isResetting = menuImagesState.resettingSlot == slot
    val isBusy = isCompressing || isSaving || isResetting

    val decodedBitmap = remember(displayBase64) {
        if (displayBase64 != null) {
            ImageCompressionHelper.decodeBase64ToBitmap(displayBase64)?.asImageBitmap()
        } else {
            null
        }
    }

    val statusText = when {
        draftBase64 != null -> stringResource(R.string.admin_menu_img_badge_preview)
        savedBase64 != null -> stringResource(R.string.admin_menu_img_badge_custom)
        else -> stringResource(R.string.admin_menu_img_badge_default)
    }
    val statusColor = when {
        draftBase64 != null -> colors.boutiqueBlue
        savedBase64 != null -> colors.greenDark
        else -> colors.cardSubtitle
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.pureWhite,
        border = BorderStroke(
            width = if (draftBase64 != null) 1.5.dp else 1.dp,
            color = if (draftBase64 != null) colors.boutiqueBlue else colors.fieldBorderDefault
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_menu_img_card_${slot.slotId}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(titleRes),
                    color = colors.inkBlack,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Preview area (pre-save preview when staged, otherwise current active image)
            val previewModifier = when (slot) {
                MenuImageSlot.COVER_1,
                MenuImageSlot.COVER_2,
                MenuImageSlot.COVER_3 -> Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                MenuImageSlot.PROFESSIONAL_STUDY -> Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 5.2f)
                MenuImageSlot.PROVIDERS_BANNER,
                MenuImageSlot.SPECIAL_OFFER -> Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp, max = 190.dp)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = previewModifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF040A1E))
                    .testTag("admin_menu_img_preview_${slot.slotId}")
            ) {
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = stringResource(titleRes),
                        contentScale = if (slot == MenuImageSlot.PROFESSIONAL_STUDY) {
                            ContentScale.FillWidth
                        } else {
                            ContentScale.Fit
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(slot.defaultDrawableRes),
                        contentDescription = stringResource(titleRes),
                        contentScale = if (slot == MenuImageSlot.PROFESSIONAL_STUDY) {
                            ContentScale.FillWidth
                        } else {
                            ContentScale.Fit
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (draftBase64 != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.boutiqueBlue.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .testTag("admin_menu_img_draft_badge_${slot.slotId}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.pureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.admin_menu_img_badge_preview),
                                color = colors.pureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (isCompressing) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Pick Image button
            OutlinedButton(
                onClick = onSelectImageClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, colors.boutiqueBlue),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.pureWhite,
                    contentColor = colors.boutiqueBlue
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_menu_img_pick_${slot.slotId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (draftBase64 != null) R.string.admin_menu_img_change_btn
                        else R.string.admin_menu_img_pick_btn
                    ),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }

            // Save & Cancel Preview buttons when an image is staged before saving
            if (draftBase64 != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDiscardDraftClick,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.fieldBorderDefault),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.pureWhite,
                            contentColor = colors.inkBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("admin_menu_img_discard_${slot.slotId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.admin_menu_img_cancel_preview_btn),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onSaveClick,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.greenPrimary,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("admin_menu_img_save_${slot.slotId}")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = colors.pureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isSaving) R.string.admin_menu_img_saving_btn
                                else R.string.admin_menu_img_save_btn
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (savedBase64 != null) {
                TextButton(
                    onClick = onRequestResetClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .align(Alignment.End)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_menu_img_reset_${slot.slotId}")
                ) {
                    if (isResetting) {
                        CircularProgressIndicator(
                            color = colors.errorText,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = colors.errorText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.admin_menu_img_reset_btn),
                        color = colors.errorText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@StringRes
private fun slotTitleResFor(slot: MenuImageSlot): Int = when (slot) {
    MenuImageSlot.COVER_1 -> R.string.admin_menu_img_slot_cover_1
    MenuImageSlot.COVER_2 -> R.string.admin_menu_img_slot_cover_2
    MenuImageSlot.COVER_3 -> R.string.admin_menu_img_slot_cover_3
    MenuImageSlot.PROVIDERS_BANNER -> R.string.admin_menu_img_slot_providers
    MenuImageSlot.SPECIAL_OFFER -> R.string.admin_menu_img_slot_special_offer
    MenuImageSlot.PROFESSIONAL_STUDY -> R.string.admin_menu_img_slot_prof_study
}
