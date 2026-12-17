package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RelationRepository
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.PeachTextField
import com.example.ui.theme.LocalRelationColors

@Composable
fun LoginScreen(
    uiState: FormUiState,
    userEmail: String,
    onNomChange: (String) -> Unit,
    onVilleChange: (String) -> Unit,
    onWhatsappChange: (String) -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onConnectClick: () -> Unit
) {
    val colors = LocalRelationColors.current
    val scrollState = rememberScrollState()
    var showConfirmDialog by remember { mutableStateOf(false) }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = colors.pureWhite,
            titleContentColor = colors.inkBlack,
            textContentColor = colors.inkBlack,
            title = {
                Text(
                    text = stringResource(R.string.binding_confirm_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringResource(R.string.binding_confirm_message),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onConnectClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenDark,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("login_binding_confirm_cta")
                ) {
                    Text(
                        text = stringResource(R.string.binding_confirm_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("login_binding_cancel_cta")
                ) {
                    Text(
                        text = stringResource(R.string.binding_cancel_cta),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.24f,
        bottomBackdropOverlayBottomAlpha = 0.28f,
        bottomBackdropHeightFraction = 0.46f,
        bottomBackdropTag = "form_orange_bottom_backdrop",
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            RelationLoginBrandHeader()

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.login_title),
                color = colors.pureWhite,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )

            if (userEmail.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.pureWhite.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.35f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = colors.greenPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = userEmail,
                            color = colors.inkBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            PeachTextField(
                value = uiState.nom,
                onValueChange = onNomChange,
                placeholder = stringResource(R.string.login_placeholder_nom),
                leadingEmoji = stringResource(R.string.emoji_person),
                isError = FormFieldKey.NOM in uiState.loginInvalidFields,
                errorMessage = stringResource(R.string.err_nom),
                audioSpokenText = stringResource(R.string.login_placeholder_nom),
                audioTestTag = "login_audio_nom",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                testTag = "login_input_nom"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PeachTextField(
                value = uiState.ville,
                onValueChange = onVilleChange,
                placeholder = stringResource(R.string.login_placeholder_ville),
                leadingEmoji = stringResource(R.string.emoji_city),
                isError = FormFieldKey.VILLE in uiState.loginInvalidFields,
                errorMessage = stringResource(R.string.err_ville),
                audioSpokenText = stringResource(R.string.login_placeholder_ville),
                audioTestTag = "login_audio_ville",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                enableCitySuggestions = true,
                testTag = "login_input_ville"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PeachTextField(
                value = uiState.whatsapp,
                onValueChange = { if (!uiState.isAccountBound) onWhatsappChange(it) },
                placeholder = stringResource(R.string.login_placeholder_whatsapp),
                leadingEmoji = stringResource(R.string.emoji_phone),
                isError = FormFieldKey.WHATSAPP in uiState.loginInvalidFields,
                errorMessage = stringResource(R.string.err_whatsapp),
                enabled = !uiState.isAccountBound,
                audioSpokenText = stringResource(R.string.login_placeholder_whatsapp),
                audioTestTag = "login_audio_whatsapp",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                testTag = "login_input_whatsapp"
            )

            Spacer(modifier = Modifier.height(16.dp))

            LoginConsentCheckboxRow(
                checked = uiState.loginConsentChecked,
                isError = uiState.loginConsentError,
                onCheckedChange = onConsentChange,
                testTag = "login_consent_checkbox"
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val readyForBindDialog = !uiState.isAccountBound &&
                        uiState.nom.trim().length >= 3 &&
                        uiState.ville.trim().length >= 2 &&
                        RelationRepository.normalizePhoneNumber(uiState.whatsapp).length in 8..15 &&
                        uiState.loginConsentChecked
                    if (readyForBindDialog) {
                        showConfirmDialog = true
                    } else {
                        onConnectClick()
                    }
                },
                enabled = !uiState.isSavingProfileAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.greenDark,
                    contentColor = colors.pureWhite
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 2.dp
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("login_button")
            ) {
                if (uiState.isSavingProfileAction) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colors.pureWhite,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = stringResource(R.string.login_btn_connect),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
