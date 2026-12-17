package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppUpdateStatus
import com.example.data.AppUpdateUiState
import com.example.data.ImageCompressionHelper
import com.example.data.PartnerWallet
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.components.appWhiteOutlinedTextFieldColors
import com.example.ui.theme.LocalRelationColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TakeFrontSelfieContract : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent {
        return super.createIntent(context, input).apply {
            putExtra("android.intent.extras.CAMERA_FACING", 1)
            putExtra("android.intent.extras.LENS_FACING_FRONT", 1)
            putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
        }
    }
}

@Composable
fun RelationProfileDrawerContent(
    uiState: FormUiState,
    userEmail: String,
    isAdmin: Boolean = false,
    adminPendingCount: Int = 0,
    hasPartnerSpaceAccess: Boolean = false,
    isPartnerUser: Boolean = false,
    partnerWallets: List<PartnerWallet> = emptyList(),
    onTakeSelfieClick: () -> Unit,
    onOpenSecuritySetup: () -> Unit,
    onOpenDisableSecurity: () -> Unit,
    onOpenIdentityVerification: () -> Unit,
    onOpenSignPartnership: () -> Unit = {},
    onOpenPartnerSpace: () -> Unit = {},
    onOpenPartnerWallet: () -> Unit = {},
    onOpenAdminPartnerships: () -> Unit = {},
    appUpdateState: AppUpdateUiState = AppUpdateUiState(),
    onOpenAppUpdate: () -> Unit = {},
    onCheckForUpdateClick: () -> Unit = {},
    onQrInstallClick: () -> Unit = {},
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val notProvided = stringResource(R.string.profile_not_provided)
    val displayName = uiState.nom.trim().ifBlank { notProvided }
    val selfieBitmap = remember(uiState.selfiePhotoBase64) {
        if (uiState.selfiePhotoBase64.isBlank()) {
            null
        } else {
            ImageCompressionHelper.decodeBase64ToBitmap(uiState.selfiePhotoBase64)
        }
    }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var isSigningOut by remember { mutableStateOf(false) }
    var showAppUpdateQrDialog by remember { mutableStateOf(false) }
    val signOutScope = rememberCoroutineScope()

    if (showAppUpdateQrDialog) {
        AppUpdateQrDialog(
            appUpdateState = appUpdateState,
            onDismiss = { showAppUpdateQrDialog = false },
            onInstallClick = {
                showAppUpdateQrDialog = false
                onQrInstallClick()
            }
        )
    }

    if (showSignOutConfirmDialog) {
        SignOutConfirmationDialog(
            isSigningOut = isSigningOut,
            onDismiss = {
                if (!isSigningOut) {
                    showSignOutConfirmDialog = false
                }
            },
            onConfirmSignOut = {
                if (!isSigningOut) {
                    isSigningOut = true
                    signOutScope.launch {
                        delay(250L)
                        onSignOutClick()
                    }
                }
            }
        )
    }

    ModalDrawerSheet(
        drawerContainerColor = colors.pureWhite,
        drawerContentColor = colors.inkBlack,
        modifier = modifier.widthIn(max = 330.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
            // Top orange profile header: Name -> Round Selfie Frame -> Camera-only button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.brandOrange)
            ) {
                Image(
                    painter = painterResource(R.drawable.bg_orange_menu),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.20f,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                Text(
                    text = stringResource(R.string.profile_drawer_title),
                    color = colors.pureWhite.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = displayName,
                    color = colors.inkBlack,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("profile_drawer_name")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(106.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.peachFill,
                        border = BorderStroke(3.dp, colors.pureWhite),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("profile_selfie_frame")
                    ) {
                        if (selfieBitmap != null) {
                            Image(
                                bitmap = selfieBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_profile_selfie),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = stringResource(R.string.cd_profile_selfie),
                                    tint = colors.peachPlaceholder,
                                    modifier = Modifier.size(54.dp)
                                )
                            }
                        }
                    }

                    if (uiState.isSavingProfileAction) {
                        CircularProgressIndicator(
                            color = colors.greenDark,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onTakeSelfieClick,
                    enabled = !uiState.isSavingProfileAction,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pureWhite,
                        contentColor = colors.inkBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("profile_take_selfie_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = colors.brandOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (selfieBitmap == null) R.string.profile_take_selfie
                            else R.string.profile_retake_selfie
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.profile_selfie_camera_only),
                    color = colors.inkBlack.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp)
                )
                }
            }

            // User Details Section
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                if (isPartnerUser) {
                    val displayedBalanceCfa = if (partnerWallets.size == 1) {
                        partnerWallets.first().balanceCfa
                    } else {
                        partnerWallets.sumOf { it.balanceCfa }
                    }
                    Surface(
                        onClick = onOpenPartnerWallet,
                        shape = RoundedCornerShape(12.dp),
                        color = colors.greenPrimary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("profile_wallet_info_row")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            ProfileInfoRow(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                label = stringResource(R.string.profile_label_wallet),
                                value = stringResource(R.string.profile_wallet_balance_format, displayedBalanceCfa)
                            )
                        }
                    }
                }
                ProfileInfoRow(
                    icon = Icons.Rounded.LocationCity,
                    label = stringResource(R.string.profile_label_ville),
                    value = uiState.ville.trim().ifBlank { notProvided }
                )
                ProfileInfoRow(
                    icon = Icons.Rounded.Phone,
                    label = stringResource(R.string.profile_label_phone),
                    value = uiState.whatsapp.trim().ifBlank { notProvided }
                )
                ProfileInfoRow(
                    icon = Icons.Rounded.Email,
                    label = stringResource(R.string.profile_label_gmail),
                    value = userEmail.trim().ifBlank { notProvided }
                )
            }

            HorizontalDivider(color = colors.recapDivider)

            // Security Code & Identity Verification Section
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                if (!uiState.isSecurityCodeEnabled) {
                    Button(
                        onClick = onOpenSecuritySetup,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.greenPrimary,
                            contentColor = colors.pureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("profile_activate_pin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pin_btn_activate),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.greenHighlight.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.greenHighlight.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_pin_enabled_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.greenDark,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.pin_status_enabled),
                                    color = colors.greenDark,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = onOpenSecuritySetup,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("profile_change_pin_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.pin_btn_change),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenDisableSecurity,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.pin_btn_disable),
                                        color = colors.errorBorder,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenIdentityVerification,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, colors.brandOrange),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("profile_identity_verification_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = colors.brandOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.id_btn_profile),
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                        )
                        val isVerifiedStatus = uiState.idVerified ||
                            uiState.idStatus == com.example.data.RelationRepository.ID_STATUS_VERIFIED
                        val isRefusedStatus = !isVerifiedStatus &&
                            uiState.idStatus == com.example.data.RelationRepository.ID_STATUS_REJECTED
                        val isPendingAdminStatus = !isVerifiedStatus && !isRefusedStatus &&
                            uiState.idStatus.isNotBlank()
                        val statusText = when {
                            isVerifiedStatus -> stringResource(R.string.id_status_verified)
                            isRefusedStatus -> stringResource(R.string.id_drawer_refused_status)
                            isPendingAdminStatus -> uiState.idStatus
                            else -> stringResource(R.string.id_status_pending)
                        }
                        val statusColor = when {
                            isVerifiedStatus -> colors.greenPrimary
                            isRefusedStatus -> colors.errorBorder
                            isPendingAdminStatus -> colors.brandOrange
                            else -> colors.cardSubtitle
                        }
                        Text(
                            text = statusText,
                            color = statusColor,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isVerifiedStatus || isRefusedStatus || isPendingAdminStatus) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        )
                    }
                }

                // Option SIGNER UN PARTENARIAT
                Button(
                    onClick = onOpenSignPartnership,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.boutiqueBlue,
                        contentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("profile_sign_partnership_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Handshake,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profile_btn_sign_partnership),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasPartnerSpaceAccess) {
                    OutlinedButton(
                        onClick = onOpenPartnerSpace,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, colors.greenPrimary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("profile_my_partner_space_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = colors.greenPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_btn_my_partner_space),
                            color = colors.greenDark,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isAdmin) {
                    Button(
                        onClick = onOpenAdminPartnerships,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.amountBoxBlack,
                            contentColor = colors.pureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("profile_admin_partnerships_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = colors.brandOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_btn_admin_partnerships),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (adminPendingCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(colors.greenPrimary)
                                    .border(1.5.dp, colors.pureWhite, CircleShape)
                                    .testTag("profile_admin_pending_dot")
                            )
                        }
                    }
                }

                // Option MISE À JOUR DE L'APPLICATION juste en bas des autres informations
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (appUpdateState.isUpdateAvailable) {
                        colors.greenHighlight.copy(alpha = 0.14f)
                    } else {
                        colors.searchBarBg.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (appUpdateState.isUpdateAvailable) {
                            colors.greenPrimary.copy(alpha = 0.55f)
                        } else {
                            colors.recapDivider
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_app_update_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = if (appUpdateState.isUpdateAvailable) {
                                    colors.greenPrimary
                                } else {
                                    colors.inkBlack
                                },
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.app_update_section_title),
                                    color = colors.inkBlack,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    ),
                                    modifier = Modifier.testTag("profile_app_update_title")
                                )
                                Text(
                                    text = "Version installée : v${appUpdateState.installedVersionName}",
                                    color = colors.cardSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                if (!appUpdateState.isUpdateAvailable) {
                                    IconButton(
                                        onClick = onCheckForUpdateClick,
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("profile_update_refresh_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Vérifier les mises à jour",
                                            tint = colors.cardSubtitle,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showAppUpdateQrDialog = true },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("profile_update_qr_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = stringResource(R.string.cd_app_update_qr),
                                        tint = colors.inkBlack,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (appUpdateState.isUpdateAvailable) {
                            if (appUpdateState.latestVersionName.isNotBlank()) {
                                Text(
                                    text = "Nouvelle version disponible : v${appUpdateState.latestVersionName}",
                                    color = colors.greenDark,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                            Button(
                                onClick = onOpenAppUpdate,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.greenPrimary,
                                    contentColor = colors.pureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("profile_update_available_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.app_update_available_button),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                )
                            }
                        } else if (appUpdateState.status == AppUpdateStatus.CHECKING) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.greenPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.app_update_checking),
                                    color = colors.cardSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp
                                    ),
                                    modifier = Modifier.testTag("profile_update_checking_text")
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.greenPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.app_update_up_to_date),
                                    color = colors.greenDark,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    ),
                                    modifier = Modifier.testTag("profile_update_up_to_date_text")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
            }

            HorizontalDivider(color = colors.recapDivider)

            // Sign Out button at the very bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = { showSignOutConfirmDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorBorder,
                        contentColor = colors.pureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.auth_sign_out),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    val colors = LocalRelationColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = CircleShape,
            color = colors.peachFill.copy(alpha = 0.45f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.brandOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = colors.recapLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
            )
            Text(
                text = value,
                color = colors.inkBlack,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SecurityCodeSetupDialog(
    isChangingExisting: Boolean = false,
    onVerifyOldPin: ((String, (Boolean) -> Unit) -> Unit)? = null,
    onConfirmChangePin: ((String, String) -> Unit)? = null,
    onConfirmChangePinWithResult: ((String, String, (Boolean) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit = {},
    onConfirmPinWithResult: ((String, (Boolean) -> Unit) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    var step by remember(isChangingExisting) { mutableIntStateOf(if (isChangingExisting) 0 else 1) }
    var oldPin by remember { mutableStateOf("") }
    var verifiedOldPin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var secondPin by remember { mutableStateOf("") }
    var isVerifyingOld by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val isProcessing = isVerifyingOld || isSubmitting

    val errLength = stringResource(R.string.pin_err_length)
    val errMismatch = stringResource(R.string.pin_err_mismatch)
    val errWrongOld = stringResource(R.string.pin_change_wrong_old)
    val errSaveFailed = stringResource(R.string.pin_save_failed)

    AlertDialog(
        onDismissRequest = {
            if (!isProcessing) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isProcessing,
            dismissOnClickOutside = !isProcessing
        ),
        containerColor = colors.pureWhite,
        title = {
            Text(
                text = stringResource(
                    if (isChangingExisting) R.string.pin_change_dialog_title
                    else R.string.pin_dialog_title
                ),
                color = colors.inkBlack,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = when (step) {
                        0 -> stringResource(R.string.pin_change_old_step)
                        1 -> stringResource(
                            if (isChangingExisting) R.string.pin_change_new_step
                            else R.string.pin_dialog_step1
                        )
                        else -> stringResource(
                            if (isChangingExisting) R.string.pin_change_confirm_step
                            else R.string.pin_dialog_step2
                        )
                    },
                    color = colors.cardSubtitle,
                    style = MaterialTheme.typography.bodyMedium
                )
                val currentStepLabel = when (step) {
                    0 -> stringResource(R.string.pin_change_label_old)
                    1 -> stringResource(
                        if (isChangingExisting) R.string.pin_change_label_new
                        else R.string.pin_dialog_label_code
                    )
                    else -> stringResource(
                        if (isChangingExisting) R.string.pin_change_label_confirm
                        else R.string.pin_dialog_label_confirm
                    )
                }
                OutlinedTextField(
                    value = when (step) {
                        0 -> oldPin
                        1 -> firstPin
                        else -> secondPin
                    },
                    onValueChange = { raw ->
                        if (!isProcessing) {
                            val digits = raw.filter { it.isDigit() }.take(4)
                            when (step) {
                                0 -> oldPin = digits
                                1 -> firstPin = digits
                                else -> secondPin = digits
                            }
                            errorMsg = null
                        }
                    },
                    enabled = !isProcessing,
                    readOnly = isProcessing,
                    label = { Text(text = currentStepLabel) },
                    trailingIcon = {
                        SmallWhiteAudioIcon(
                            spokenText = currentStepLabel,
                            testTag = "pin_setup_audio_icon"
                        )
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                    colors = appWhiteOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(
                            when (step) {
                                0 -> "pin_input_old"
                                1 -> "pin_input_first"
                                else -> "pin_input_confirm"
                            }
                        )
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = colors.errorBorder,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.testTag("pin_dialog_error_text")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isProcessing) return@Button
                    when (step) {
                        0 -> {
                            if (oldPin.length != 4) {
                                errorMsg = errLength
                            } else if (onVerifyOldPin != null) {
                                isVerifyingOld = true
                                errorMsg = null
                                val candidate = oldPin
                                onVerifyOldPin(candidate) { isValid ->
                                    isVerifyingOld = false
                                    if (isValid) {
                                        verifiedOldPin = candidate
                                        step = 1
                                        errorMsg = null
                                    } else {
                                        oldPin = ""
                                        errorMsg = errWrongOld
                                    }
                                }
                            } else {
                                verifiedOldPin = oldPin
                                step = 1
                                errorMsg = null
                            }
                        }
                        1 -> {
                            if (firstPin.length != 4) {
                                errorMsg = errLength
                            } else {
                                step = 2
                                errorMsg = null
                            }
                        }
                        else -> {
                            if (secondPin.length != 4) {
                                errorMsg = errLength
                            } else if (secondPin != firstPin) {
                                errorMsg = errMismatch
                                secondPin = ""
                            } else if (isChangingExisting && onConfirmChangePinWithResult != null) {
                                isSubmitting = true
                                errorMsg = null
                                onConfirmChangePinWithResult(verifiedOldPin, firstPin) { ok ->
                                    isSubmitting = false
                                    if (ok) {
                                        onDismiss()
                                    } else {
                                        errorMsg = errWrongOld
                                    }
                                }
                            } else if (isChangingExisting && onConfirmChangePin != null) {
                                onConfirmChangePin(verifiedOldPin, firstPin)
                            } else if (!isChangingExisting && onConfirmPinWithResult != null) {
                                isSubmitting = true
                                errorMsg = null
                                onConfirmPinWithResult(firstPin) { ok ->
                                    isSubmitting = false
                                    if (ok) {
                                        onDismiss()
                                    } else {
                                        errorMsg = errSaveFailed
                                    }
                                }
                            } else {
                                onConfirmPin(firstPin)
                            }
                        }
                    }
                },
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.greenPrimary,
                    contentColor = colors.pureWhite,
                    disabledContainerColor = colors.greenPrimary.copy(alpha = 0.78f),
                    disabledContentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("pin_dialog_confirm_button")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        color = colors.pureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .size(18.dp)
                            .testTag("pin_dialog_loading_indicator")
                    )
                } else {
                    Text(
                        text = when {
                            step < 2 -> "Suivant"
                            isChangingExisting -> stringResource(R.string.pin_change_save)
                            else -> stringResource(R.string.pin_dialog_save)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (isProcessing) return@TextButton
                    if (step == 2) {
                        step = 1
                        secondPin = ""
                        errorMsg = null
                    } else {
                        onDismiss()
                    }
                },
                enabled = !isProcessing,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("pin_dialog_dismiss_button")
            ) {
                Text(
                    text = if (step == 2) "Retour" else stringResource(R.string.pin_dialog_cancel),
                    color = colors.cardSubtitle
                )
            }
        },
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 420.dp)
            .testTag("pin_setup_dialog")
    )
}

@Composable
fun DisableSecurityCodeDialog(
    onDismiss: () -> Unit,
    onVerifyAndDisable: (String) -> Unit = {},
    onVerifyAndDisableWithResult: ((String, (Boolean) -> Unit) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    var currentPin by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val errLength = stringResource(R.string.pin_err_length)
    val errWrong = stringResource(R.string.pin_lock_wrong)

    AlertDialog(
        onDismissRequest = {
            if (!isSubmitting) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isSubmitting,
            dismissOnClickOutside = !isSubmitting
        ),
        containerColor = colors.pureWhite,
        title = {
            Text(
                text = stringResource(R.string.pin_disable_title),
                color = colors.inkBlack,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.pin_disable_subtitle),
                    color = colors.cardSubtitle,
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { raw ->
                        if (!isSubmitting) {
                            currentPin = raw.filter { it.isDigit() }.take(4)
                            errorMsg = null
                        }
                    },
                    enabled = !isSubmitting,
                    readOnly = isSubmitting,
                    label = { Text(stringResource(R.string.pin_dialog_label_code)) },
                    trailingIcon = {
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.pin_dialog_label_code),
                            testTag = "pin_disable_audio_icon"
                        )
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                    colors = appWhiteOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pin_disable_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = colors.errorBorder,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.testTag("pin_disable_error_text")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    if (currentPin.length != 4) {
                        errorMsg = errLength
                    } else if (onVerifyAndDisableWithResult != null) {
                        isSubmitting = true
                        errorMsg = null
                        val candidate = currentPin
                        onVerifyAndDisableWithResult(candidate) { ok ->
                            isSubmitting = false
                            if (ok) {
                                onDismiss()
                            } else {
                                currentPin = ""
                                errorMsg = errWrong
                            }
                        }
                    } else {
                        onVerifyAndDisable(currentPin)
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorBorder,
                    contentColor = colors.pureWhite,
                    disabledContainerColor = colors.errorBorder.copy(alpha = 0.78f),
                    disabledContentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("pin_disable_confirm_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = colors.pureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .size(18.dp)
                            .testTag("pin_disable_loading_indicator")
                    )
                } else {
                    Text(stringResource(R.string.pin_btn_disable), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (!isSubmitting) onDismiss()
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("pin_disable_cancel_button")
            ) {
                Text(stringResource(R.string.pin_dialog_cancel), color = colors.cardSubtitle)
            }
        },
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 420.dp)
            .testTag("pin_disable_dialog")
    )
}

@Composable
fun SecurityCodeLockScreen(
    onSubmitPin: (String) -> Unit = {},
    onSignOutClick: () -> Unit,
    onSubmitPinWithResult: ((String, (Boolean) -> Unit) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    var pinInput by remember { mutableStateOf("") }
    var isUnlocking by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var isSigningOut by remember { mutableStateOf(false) }
    val signOutScope = rememberCoroutineScope()
    val errLength = stringResource(R.string.pin_err_length)
    val errWrong = stringResource(R.string.pin_lock_wrong)

    if (showSignOutConfirmDialog) {
        SignOutConfirmationDialog(
            isSigningOut = isSigningOut,
            onDismiss = {
                if (!isSigningOut) {
                    showSignOutConfirmDialog = false
                }
            },
            onConfirmSignOut = {
                if (!isSigningOut) {
                    isSigningOut = true
                    signOutScope.launch {
                        delay(250L)
                        onSignOutClick()
                    }
                }
            }
        )
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.24f,
        bottomBackdropOverlayBottomAlpha = 0.28f,
        bottomBackdropHeightFraction = 0.46f,
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Surface(
                shape = CircleShape,
                shadowElevation = 8.dp,
                border = BorderStroke(2.dp, colors.pureWhite),
                modifier = Modifier.size(86.dp)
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

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.pureWhite,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.brandOrange,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.pin_lock_title),
                        color = colors.inkBlack,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.pin_lock_subtitle),
                        color = colors.cardSubtitle,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            if (!isUnlocking) {
                                pinInput = raw.filter { it.isDigit() }.take(4)
                                localError = null
                            }
                        },
                        enabled = !isUnlocking,
                        readOnly = isUnlocking,
                        label = { Text(stringResource(R.string.pin_dialog_label_code)) },
                        trailingIcon = {
                            SmallWhiteAudioIcon(
                                spokenText = stringResource(R.string.pin_dialog_label_code),
                                testTag = "pin_lock_audio_icon"
                            )
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                        colors = appWhiteOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pin_lock_input")
                    )

                    if (localError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = localError.orEmpty(),
                            color = colors.errorBorder,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.testTag("pin_lock_error_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (isUnlocking) return@Button
                            if (pinInput.length != 4) {
                                localError = errLength
                            } else if (onSubmitPinWithResult != null) {
                                isUnlocking = true
                                localError = null
                                val candidate = pinInput
                                onSubmitPinWithResult(candidate) { ok ->
                                    isUnlocking = false
                                    if (!ok) {
                                        pinInput = ""
                                        localError = errWrong
                                    }
                                }
                            } else {
                                onSubmitPin(pinInput)
                                pinInput = ""
                            }
                        },
                        enabled = !isUnlocking,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.greenDark,
                            contentColor = colors.pureWhite,
                            disabledContainerColor = colors.greenDark.copy(alpha = 0.78f),
                            disabledContentColor = colors.pureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pin_lock_unlock_button")
                    ) {
                        if (isUnlocking) {
                            CircularProgressIndicator(
                                color = colors.pureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("pin_lock_loading_indicator")
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.pin_lock_unlock),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = { if (!isUnlocking) showSignOutConfirmDialog = true },
                        enabled = !isUnlocking,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auth_sign_out),
                            color = colors.errorBorder,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SignOutConfirmationDialog(
    isSigningOut: Boolean,
    onDismiss: () -> Unit,
    onConfirmSignOut: () -> Unit
) {
    val colors = LocalRelationColors.current
    AlertDialog(
        onDismissRequest = {
            if (!isSigningOut) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        ),
        containerColor = colors.pureWhite,
        titleContentColor = colors.inkBlack,
        textContentColor = colors.inkBlack,
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.auth_sign_out_confirm_message),
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 22.sp
                    )
                )
                if (isSigningOut) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("sign_out_loading_row")
                    ) {
                        CircularProgressIndicator(
                            color = colors.errorBorder,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier
                                .size(20.dp)
                                .testTag("sign_out_loading_indicator")
                        )
                        Text(
                            text = stringResource(R.string.auth_sign_out_loading),
                            color = colors.cardSubtitle,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSignOut,
                enabled = !isSigningOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorBorder,
                    contentColor = colors.pureWhite
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sign_out_confirm_button")
            ) {
                if (isSigningOut) {
                    CircularProgressIndicator(
                        color = colors.pureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.auth_sign_out_confirm_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSigningOut,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sign_out_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.auth_sign_out_cancel),
                    color = colors.cardSubtitle,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 420.dp)
            .testTag("sign_out_confirm_dialog")
    )
}

@Composable
private fun AppUpdateQrDialog(
    appUpdateState: AppUpdateUiState,
    onDismiss: () -> Unit,
    onInstallClick: () -> Unit
) {
    val colors = LocalRelationColors.current
    val qrTargetUrl = remember(
        appUpdateState.apkDownloadUrl,
        appUpdateState.apkReleaseId,
        appUpdateState.latestVersionCode
    ) {
        appUpdateState.apkDownloadUrl.trim()
    }
    val qrBitmap = remember(qrTargetUrl, appUpdateState.hasDownloadableApk) {
        if (appUpdateState.hasDownloadableApk && qrTargetUrl.isNotBlank()) {
            QrCodeBitmapHelper.createQrImageBitmap(qrTargetUrl, sizePx = 560)
        } else {
            null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.pureWhite,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .testTag("app_update_qr_dialog")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_update_qr_dialog_title),
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            )
                            val versionLabel = if (appUpdateState.latestVersionCode > 0L &&
                                appUpdateState.latestVersionName.isNotBlank()
                            ) {
                                "v${appUpdateState.latestVersionName}"
                            } else {
                                "v${appUpdateState.installedVersionName}"
                            }
                            Text(
                                text = versionLabel,
                                color = colors.greenDark,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("app_update_qr_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.app_update_qr_close),
                                tint = colors.cardSubtitle,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.app_update_qr_dialog_subtitle),
                        color = colors.cardSubtitle,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                    )

                    // Cadre contenant le QR code
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.pureWhite,
                        border = BorderStroke(2.dp, colors.inkBlack),
                        shadowElevation = 2.dp,
                        modifier = Modifier.testTag("app_update_qr_frame")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = stringResource(R.string.cd_app_update_qr),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(200.dp)
                                        .testTag("app_update_qr_image")
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .size(200.dp)
                                        .padding(12.dp)
                                ) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        tint = colors.cardSubtitle.copy(alpha = 0.5f),
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.app_update_qr_empty),
                                        color = colors.cardSubtitle,
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        modifier = Modifier.testTag("app_update_qr_empty_text")
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Petit texte cliquable INSTALLER juste en dessous du QR code
                    TextButton(
                        onClick = onInstallClick,
                        enabled = appUpdateState.hasDownloadableApk,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("app_update_qr_install_text")
                    ) {
                        Text(
                            text = stringResource(R.string.app_update_qr_install_label),
                            color = if (appUpdateState.hasDownloadableApk) {
                                colors.greenPrimary
                            } else {
                                colors.cardSubtitle.copy(alpha = 0.5f)
                            },
                            textDecoration = TextDecoration.Underline,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                letterSpacing = 0.9.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

