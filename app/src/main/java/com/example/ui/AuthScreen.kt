package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.AccountBindingResult
import com.example.data.CguPolicyConfig
import com.example.data.RelationRepository
import com.example.data.UserSessionStore
import com.example.ui.components.LocalIsNightBlueFormBackdrop
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.PeachTextField
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.theme.LocalRelationColors
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun findActivity(context: Context): Activity? {
    return generateSequence(context) { (it as? ContextWrapper)?.baseContext }
        .filterIsInstance<Activity>()
        .firstOrNull()
}

private fun isProviderUnavailableException(error: Throwable): Boolean {
    if (error is GetCredentialProviderConfigurationException || error is NoCredentialException) {
        return true
    }
    val msg = error.message.orEmpty().lowercase()
    return msg.contains("no provider dependencies found") ||
        msg.contains("provider configuration") ||
        msg.contains("no credentials available") ||
        msg.contains("16:")
}

private fun buildGoogleOAuthProvider(): OAuthProvider {
    return OAuthProvider.newBuilder("google.com")
        .setScopes(listOf("email", "profile"))
        .addCustomParameter("prompt", "select_account")
        .build()
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val pending = Firebase.auth.pendingAuthResult
    if (pending != null) {
        scope.launch {
            try {
                pending.await()
                if (Firebase.auth.currentUser != null) {
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val activityContext = findActivity(context)
    if (activityContext == null) {
        onUnauthenticated()
        return
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                Firebase.auth.signInWithCredential(authCredential).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private suspend fun signInWithCredentialResult(credential: androidx.credentials.Credential): Boolean {
    if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
        Firebase.auth.signInWithCredential(authCredential).await()
        return true
    }
    return false
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Configuration Google Sign-In manquante (default_web_client_id introuvable).")
        return
    }

    val activityContext = findActivity(context)
    if (activityContext == null) {
        onAuthError("Contexte Activity requis pour la connexion Google.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val signInRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    val googleIdFallbackOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val googleIdFallbackRequest = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdFallbackOption)
        .build()

    scope.launch {
        try {
            // 1. Primary Google account picker via Credential Manager
            val result = credentialManager.getCredential(activityContext, signInRequest)
            if (signInWithCredentialResult(result.credential)) {
                onAuthSuccess()
            } else {
                onAuthError("Type d'identifiant Google inattendu.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (primaryErr: Exception) {
            if (!isProviderUnavailableException(primaryErr)) {
                Log.e(TAG, "Google Sign-In failed", primaryErr)
                onAuthError(primaryErr.localizedMessage ?: "Échec de la connexion Google.")
                return@launch
            }
            Log.w(TAG, "Primary CredentialManager option unavailable (${primaryErr.javaClass.simpleName}): trying GetGoogleIdOption fallback", primaryErr)
            try {
                val fallbackResult = credentialManager.getCredential(activityContext, googleIdFallbackRequest)
                if (signInWithCredentialResult(fallbackResult.credential)) {
                    onAuthSuccess()
                } else {
                    onAuthError("Type d'identifiant Google inattendu.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google fallback sign-in cancelled: ${e.message}", e)
                onAuthCancelled()
            } catch (fallbackErr: Exception) {
                if (!isProviderUnavailableException(fallbackErr)) {
                    Log.e(TAG, "Google fallback sign-in failed", fallbackErr)
                    onAuthError(fallbackErr.localizedMessage ?: "Échec de la connexion Google.")
                    return@launch
                }
                // 3. Final automatic fallback when Play Services Credential Provider is unavailable on device:
                // Launch Firebase Google OAuth account selector without any password field.
                Log.w(TAG, "CredentialManager provider unavailable on device; launching Firebase Google OAuth picker", fallbackErr)
                try {
                    val authResult = Firebase.auth
                        .startActivityForSignInWithProvider(activityContext, buildGoogleOAuthProvider())
                        .await()
                    if (authResult.user != null || Firebase.auth.currentUser != null) {
                        onAuthSuccess()
                    } else {
                        onAuthError("Impossible de finaliser la connexion Google.")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (oauthErr: Exception) {
                    val msg = oauthErr.message.orEmpty().lowercase()
                    when {
                        msg.contains("cancel") || msg.contains("closed") || msg.contains("dismissed") -> {
                            onAuthCancelled()
                        }
                        oauthErr is FirebaseAuthUserCollisionException -> {
                            onAuthError("Ce compte Google est déjà associé à un autre identifiant.")
                        }
                        oauthErr is FirebaseAuthException -> {
                            Log.e(TAG, "Firebase Google OAuth error: ${oauthErr.errorCode}", oauthErr)
                            onAuthError(oauthErr.localizedMessage ?: "Échec de la sélection du compte Google.")
                        }
                        else -> {
                            Log.e(TAG, "Firebase Google OAuth error", oauthErr)
                            onAuthError(oauthErr.localizedMessage ?: "Échec de la connexion Google.")
                        }
                    }
                }
            }
        }
    }
}

fun signOutFromFirebase(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun RelationLoginBrandHeader(
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            shape = CircleShape,
            shadowElevation = 8.dp,
            border = BorderStroke(2.dp, colors.pureWhite),
            modifier = Modifier.size(92.dp)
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

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = if (isNightBlue) Color(0xFF93C5FD) else colors.pureBlack,
                        fontWeight = FontWeight.ExtraBold
                    )
                ) {
                    append(stringResource(R.string.brand_relation))
                }
                append(" ")
                withStyle(SpanStyle(color = colors.pureWhite, fontWeight = FontWeight.ExtraBold)) {
                    append(stringResource(R.string.brand_mg))
                }
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite.copy(alpha = if (isNightBlue) 0.14f else 0.22f),
            border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.login_presentation_text),
                color = if (isNightBlue) colors.pureWhite else colors.inkBlack,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun LoginConsentCheckboxRow(
    checked: Boolean,
    isError: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.pureWhite,
            border = BorderStroke(
                width = if (isError) 1.8.dp else 1.dp,
                color = if (isError) colors.errorBorder else colors.fieldBorderDefault
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onCheckedChange(!checked) }
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.greenDark,
                        uncheckedColor = colors.inkBlack,
                        checkmarkColor = colors.pureWhite
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.login_consent_checkbox),
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                SmallWhiteAudioIcon(
                    spokenText = stringResource(R.string.login_consent_checkbox),
                    testTag = "${testTag}_audio"
                )
            }
        }
        if (isError) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.login_err_consent),
                color = if (isNightBlue) colors.formErrorTextLight else colors.errorText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onBindingAttemptStarted: () -> Unit = {},
    onBindingFinished: () -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val hostActivity = remember(context) { findActivity(context) }
    val credentialManager = remember(hostActivity, context) {
        CredentialManager.create(hostActivity ?: context)
    }
    val sessionStore = remember(context) { UserSessionStore(context.applicationContext) }
    val repository = remember(context) {
        val db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
        RelationRepository(db, Firebase.auth)
    }

    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var showBindingConfirmDialog by remember { mutableStateOf(false) }

    var nom by rememberSaveable { mutableStateOf("") }
    var ville by rememberSaveable { mutableStateOf("") }
    var whatsapp by rememberSaveable { mutableStateOf("") }
    var consentChecked by rememberSaveable { mutableStateOf(false) }

    var invalidFields by remember { mutableStateOf<Set<FormFieldKey>>(emptySet()) }
    var consentError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val cancelledMessage = stringResource(R.string.auth_error_cancelled)
    val fillRequiredMsg = stringResource(R.string.login_err_fill_required)
    val phoneRequiredMsg = stringResource(R.string.login_err_phone_required)
    val consentRequiredMsg = stringResource(R.string.login_err_consent)
    val gmailTakenMsg = stringResource(R.string.binding_err_gmail_taken)
    val phoneTakenMsg = stringResource(R.string.binding_err_phone_taken)
    val unboundCompleteMsg = stringResource(R.string.login_err_unbound_complete)

    LaunchedEffect(Unit) {
        val saved = sessionStore.loadProfile()
        if (saved.nom.isNotBlank()) nom = saved.nom
        if (saved.ville.isNotBlank()) ville = saved.ville
        if (saved.whatsapp.isNotBlank()) whatsapp = saved.whatsapp

        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = coroutineScope
        )
    }

    if (showBindingConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBindingConfirmDialog = false },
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
                        showBindingConfirmDialog = false
                        val cleanNom = nom.trim()
                        val cleanVille = ville.trim()
                        val cleanWhatsapp = whatsapp.trim()
                        val allBlank = cleanNom.isEmpty() && cleanVille.isEmpty() && cleanWhatsapp.isEmpty()

                        isSigningIn = true
                        onBindingAttemptStarted()
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                coroutineScope.launch {
                                    val acceptedCguVersion = sessionStore
                                        .loadAcceptedCguVersion()
                                        .coerceAtLeast(CguPolicyConfig.CURRENT_CGU_VERSION)
                                    when (
                                        val res = repository.verifyOrBindAccount(
                                            nomInput = cleanNom,
                                            villeInput = cleanVille,
                                            phoneInput = cleanWhatsapp,
                                            allowReconnectOnlyWhenFieldsEmpty = allBlank,
                                            acceptedCguVersion = acceptedCguVersion
                                        )
                                    ) {
                                        is AccountBindingResult.Success -> {
                                            sessionStore.saveProfile(
                                                nom = res.profile.nom,
                                                ville = res.profile.ville,
                                                whatsapp = res.profile.whatsapp
                                            )
                                            isSigningIn = false
                                            onBindingFinished()
                                            onAuthSuccess()
                                        }
                                        AccountBindingResult.EmailAlreadyBoundToDifferentPhone -> {
                                            signOutFromFirebase(
                                                credentialManager = credentialManager,
                                                scope = coroutineScope,
                                                onSignOutComplete = {
                                                    isSigningIn = false
                                                    onBindingFinished()
                                                    invalidFields = setOf(FormFieldKey.WHATSAPP)
                                                    errorMessage = gmailTakenMsg
                                                }
                                            )
                                        }
                                        AccountBindingResult.PhoneAlreadyBoundToDifferentEmail -> {
                                            signOutFromFirebase(
                                                credentialManager = credentialManager,
                                                scope = coroutineScope,
                                                onSignOutComplete = {
                                                    isSigningIn = false
                                                    onBindingFinished()
                                                    invalidFields = setOf(FormFieldKey.WHATSAPP)
                                                    errorMessage = phoneTakenMsg
                                                }
                                            )
                                        }
                                        AccountBindingResult.NeedsRegistrationInfo -> {
                                            signOutFromFirebase(
                                                credentialManager = credentialManager,
                                                scope = coroutineScope,
                                                onSignOutComplete = {
                                                    isSigningIn = false
                                                    onBindingFinished()
                                                    invalidFields = setOf(
                                                        FormFieldKey.NOM,
                                                        FormFieldKey.VILLE,
                                                        FormFieldKey.WHATSAPP
                                                    )
                                                    errorMessage = unboundCompleteMsg
                                                }
                                            )
                                        }
                                        is AccountBindingResult.Error -> {
                                            signOutFromFirebase(
                                                credentialManager = credentialManager,
                                                scope = coroutineScope,
                                                onSignOutComplete = {
                                                    isSigningIn = false
                                                    onBindingFinished()
                                                    errorMessage = res.message
                                                }
                                            )
                                        }
                                    }
                                }
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                onBindingFinished()
                                errorMessage = msg
                            },
                            scope = coroutineScope,
                            onAuthCancelled = {
                                isSigningIn = false
                                onBindingFinished()
                                errorMessage = cancelledMessage
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenDark,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("binding_confirm_cta")
                ) {
                    Text(
                        text = stringResource(R.string.binding_confirm_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBindingConfirmDialog = false },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("binding_cancel_cta")
                ) {
                    Text(
                        text = stringResource(R.string.binding_cancel_cta),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            modifier = Modifier.testTag("binding_confirm_dialog")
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
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            RelationLoginBrandHeader()

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.login_title),
                color = colors.pureWhite,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            PeachTextField(
                value = nom,
                onValueChange = {
                    nom = it
                    invalidFields = invalidFields - FormFieldKey.NOM
                },
                placeholder = stringResource(R.string.login_placeholder_nom),
                leadingEmoji = stringResource(R.string.emoji_person),
                isError = FormFieldKey.NOM in invalidFields,
                errorMessage = stringResource(R.string.err_nom),
                audioSpokenText = stringResource(R.string.login_placeholder_nom),
                audioTestTag = "auth_audio_nom",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                testTag = "auth_input_nom"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PeachTextField(
                value = ville,
                onValueChange = {
                    ville = it
                    invalidFields = invalidFields - FormFieldKey.VILLE
                },
                placeholder = stringResource(R.string.login_placeholder_ville),
                leadingEmoji = stringResource(R.string.emoji_city),
                isError = FormFieldKey.VILLE in invalidFields,
                errorMessage = stringResource(R.string.err_ville),
                audioSpokenText = stringResource(R.string.login_placeholder_ville),
                audioTestTag = "auth_audio_ville",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words
                ),
                enableCitySuggestions = true,
                testTag = "auth_input_ville"
            )

            Spacer(modifier = Modifier.height(14.dp))

            PeachTextField(
                value = whatsapp,
                onValueChange = {
                    whatsapp = it
                    invalidFields = invalidFields - FormFieldKey.WHATSAPP
                },
                placeholder = stringResource(R.string.login_placeholder_whatsapp),
                leadingEmoji = stringResource(R.string.emoji_phone),
                isError = FormFieldKey.WHATSAPP in invalidFields,
                errorMessage = stringResource(R.string.err_whatsapp),
                audioSpokenText = stringResource(R.string.login_placeholder_whatsapp),
                audioTestTag = "auth_audio_whatsapp",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                testTag = "auth_input_whatsapp"
            )

            Spacer(modifier = Modifier.height(16.dp))

            LoginConsentCheckboxRow(
                checked = consentChecked,
                isError = consentError,
                onCheckedChange = {
                    consentChecked = it
                    consentError = false
                    errorMessage = null
                },
                testTag = "auth_consent_checkbox"
            )

            Spacer(modifier = Modifier.height(18.dp))

            val isLoading = isCheckingAutoSignIn || isSigningIn
            Button(
                onClick = {
                    errorMessage = null
                    val cleanNom = nom.trim()
                    val cleanVille = ville.trim()
                    val cleanWhatsapp = whatsapp.trim()
                    val allBlank = cleanNom.isEmpty() && cleanVille.isEmpty() && cleanWhatsapp.isEmpty()

                    if (!allBlank) {
                        val bad = linkedSetOf<FormFieldKey>()
                        if (cleanNom.length < 3) bad.add(FormFieldKey.NOM)
                        if (cleanVille.length < 2) bad.add(FormFieldKey.VILLE)
                        if (RelationRepository.normalizePhoneNumber(cleanWhatsapp).length !in 8..15) {
                            bad.add(FormFieldKey.WHATSAPP)
                        }
                        if (bad.isNotEmpty()) {
                            invalidFields = bad
                            errorMessage = if (bad == setOf(FormFieldKey.WHATSAPP)) {
                                phoneRequiredMsg
                            } else {
                                fillRequiredMsg
                            }
                            return@Button
                        }
                    }

                    if (!consentChecked) {
                        consentError = true
                        errorMessage = consentRequiredMsg
                        return@Button
                    }

                    showBindingConfirmDialog = true
                },
                enabled = !isLoading,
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
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colors.pureWhite,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.auth_btn_google),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    color = colors.formErrorTextLight,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}
