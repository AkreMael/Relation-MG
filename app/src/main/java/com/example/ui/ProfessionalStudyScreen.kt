package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.Conversation
import com.example.data.ModerationStatus
import com.example.data.ProfessionalStudyProfile
import com.example.data.PublicationBoostPayload
import com.example.data.PublicationWhatsappSharePayload
import com.example.data.isExpired
import com.example.data.rememberCurrentEpochMs
import com.example.data.toBoostPayload
import com.example.data.toWhatsappSharePayload
import com.example.ui.components.BackPillButton
import com.example.ui.components.BoostPublicationDialog
import com.example.ui.components.EditPublicationDescriptionDialog
import com.example.ui.components.EditableDescriptionField
import com.example.ui.components.ExpiredPublicationDeleteConfirmationDialog
import com.example.ui.components.FrenchCorrectionSuggestionBar
import com.example.ui.components.IndependentPhotoPreviewWindow
import com.example.ui.components.PhotoPreviewRequest
import com.example.ui.components.ProfessionalStudyCard
import com.example.ui.components.ProfessionalStudyDeleteConfirmationDialog
import com.example.ui.components.ProfessionalStudyInlineFormCard
import com.example.ui.components.PublicationExpiredOwnerOverlay
import com.example.ui.components.PublicationExpiredPublicOverlay
import com.example.ui.components.StudyProfilesSearchBar
import com.example.ui.components.UserModerationStatusCard
import com.example.ui.theme.LocalRelationColors

@Composable
fun ProfessionalStudyScreen(
    studyForm: ProfessionalStudyFormState,
    publicStudiesState: StreamUiState<List<ProfessionalStudyProfile>>,
    myStudies: List<ProfessionalStudyProfile>,
    currentUserId: String,
    onBack: () -> Unit,
    onToggleFormExpanded: () -> Unit,
    onCollapseForm: () -> Unit,
    onFullNameChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onStudyFieldOptionSelect: (String) -> Unit,
    onStudyFieldCustomChange: (String) -> Unit,
    onInstitutionChange: (String) -> Unit,
    onEducationLevelOptionSelect: (String) -> Unit,
    onEducationLevelCustomChange: (String) -> Unit,
    onDiplomaOptionSelect: (String) -> Unit,
    onDiplomaCustomChange: (String) -> Unit,
    onSpecialtyChange: (String) -> Unit,
    onSkillsChange: (String) -> Unit,
    onExperiencesChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onPickCv: () -> Unit,
    onClearCv: () -> Unit,
    onSubmitClick: () -> Unit,
    onCancelEditRefused: () -> Unit,
    onResubmitRefusedStudy: (ProfessionalStudyProfile) -> Unit,
    onDeleteStudy: (ProfessionalStudyProfile) -> Unit,
    onDownloadOrOpenCv: (ProfessionalStudyProfile) -> Unit,
    accountPhoneNumber: String = "",
    conversations: List<Conversation> = emptyList(),
    isSendingMessage: Boolean = false,
    onIncludeWhatsappChange: (Boolean) -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onOpenConversation: (String) -> Unit = {},
    onSendMessageToOwner: (ProfessionalStudyProfile, String, () -> Unit) -> Unit = { _, _, _ -> },
    onCallOwner: (String) -> Unit = {},
    onOpenWhatsapp: (String) -> Unit = {},
    onOpenWhatsappWithTitle: ((phone: String, publicationTitle: String) -> Unit)? = null,
    onOpenWhatsappPublication: ((PublicationWhatsappSharePayload) -> Unit)? = null,
    onUpdateStudyDescriptions: ((studyId: String, description: String, experiences: String, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onBoostFeedback: (String) -> Unit = {},
    onOpenBoostForm: ((PublicationBoostPayload, BoostAdPlatform) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    val listState = rememberLazyListState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var studyPendingDelete by remember { mutableStateOf<ProfessionalStudyProfile?>(null) }
    var activePhotoPreview by remember { mutableStateOf<PhotoPreviewRequest?>(null) }
    var studyForMessageComposer by remember { mutableStateOf<ProfessionalStudyProfile?>(null) }
    var studyMessageText by remember { mutableStateOf("") }
    var studyForEditDescription by remember { mutableStateOf<ProfessionalStudyProfile?>(null) }
    var editedStudyDescriptions by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }
    var boostTargetPayload by remember { mutableStateOf<PublicationBoostPayload?>(null) }
    val nowMs = rememberCurrentEpochMs()

    LaunchedEffect(studyForm.editingStudyId) {
        if (studyForm.editingStudyId != null) {
            listState.animateScrollToItem(0)
        }
    }

    val myNonPublicStudies = remember(myStudies) {
        myStudies.filter { it.visibility != "public" }
    }
    val myExpiredStudies = remember(myStudies, nowMs) {
        myStudies.filter { it.isExpired(nowMs) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF8F2))
    ) {
        val isWide = maxWidth >= 700.dp
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(if (isWide) Color(0xFFFFF3E8) else colors.pureWhite)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .then(if (isWide) Modifier.shadow(16.dp) else Modifier)
                    .background(colors.pureWhite)
                    .testTag("prof_study_screen_root")
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .testTag("prof_study_lazy_list")
                ) {
                    // Top bar + orange-accented white header
                    item(key = "prof_study_header") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                BackPillButton(onClick = onBack)

                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFFEFE3),
                                    border = BorderStroke(1.dp, colors.brandOrange.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = colors.brandOrange,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Nouvelle étude",
                                            color = colors.brandOrange,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }
                            }

                            // Hero white card with orange touches containing title, description, and CTA button
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = colors.pureWhite,
                                border = BorderStroke(1.5.dp, colors.brandOrange.copy(alpha = 0.35f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .background(colors.brandOrange)
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp)
                                            .padding(bottom = 18.dp, top = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.prof_study_page_title),
                                            color = colors.brandOrange,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 23.sp,
                                                lineHeight = 29.sp
                                            ),
                                            modifier = Modifier.testTag("prof_study_page_title")
                                        )
                                        Text(
                                            text = stringResource(R.string.prof_study_page_description),
                                            color = colors.cardSubtitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.5.sp,
                                                lineHeight = 21.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            modifier = Modifier.testTag("prof_study_page_description")
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Button(
                                            onClick = onToggleFormExpanded,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.brandOrange,
                                                contentColor = colors.pureWhite
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("prof_study_fill_cta_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EditNote,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.prof_study_open_form_cta),
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    lineHeight = 18.sp
                                                ),
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expandable form opened from this page
                    item(key = "prof_study_inline_form_item") {
                        AnimatedVisibility(
                            visible = studyForm.isExpanded,
                            enter = expandVertically(animationSpec = tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                            exit = shrinkVertically(animationSpec = tween(240, easing = FastOutSlowInEasing)) + fadeOut(tween(180))
                        ) {
                            ProfessionalStudyInlineFormCard(
                                studyForm = studyForm,
                                onCollapse = onCollapseForm,
                                onFullNameChange = onFullNameChange,
                                onCityChange = onCityChange,
                                onPhoneChange = onPhoneChange,
                                onStudyFieldOptionSelect = onStudyFieldOptionSelect,
                                onStudyFieldCustomChange = onStudyFieldCustomChange,
                                onInstitutionChange = onInstitutionChange,
                                onEducationLevelOptionSelect = onEducationLevelOptionSelect,
                                onEducationLevelCustomChange = onEducationLevelCustomChange,
                                onDiplomaOptionSelect = onDiplomaOptionSelect,
                                onDiplomaCustomChange = onDiplomaCustomChange,
                                onSpecialtyChange = onSpecialtyChange,
                                onSkillsChange = onSkillsChange,
                                onExperiencesChange = onExperiencesChange,
                                onDescriptionChange = onDescriptionChange,
                                onPickPhoto = onPickPhoto,
                                onClearPhoto = onClearPhoto,
                                onPickCv = onPickCv,
                                onClearCv = onClearCv,
                                onSubmitClick = onSubmitClick,
                                onCancelEditRefused = onCancelEditRefused,
                                onIncludeWhatsappChange = onIncludeWhatsappChange,
                                accountPhoneNumber = accountPhoneNumber
                            )
                        }
                    }

                    // Owner's pending / rejected / expired dossiers tracking
                    if (myNonPublicStudies.isNotEmpty() || myExpiredStudies.isNotEmpty()) {
                        item(key = "prof_study_tracking_header") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prof_study_my_tracking_section")
                            ) {
                                Text(
                                    text = stringResource(R.string.prof_study_my_tracking_title),
                                    color = colors.inkBlack,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp
                                    )
                                )
                                myNonPublicStudies.forEach { study ->
                                    val modStatus = ModerationStatus.fromFirestore(
                                        study.moderationStatus,
                                        study.visibility
                                    )
                                    UserModerationStatusCard(
                                        title = listOf(study.fullName, study.specialty.ifBlank { study.studyField })
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        subtitle = listOf(study.institution, study.educationLevel, study.city)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        moderationStatus = modStatus,
                                        rejectionReason = study.rejectionReason,
                                        rejectionMessage = study.rejectionMessage,
                                        retryButtonLabel = stringResource(R.string.user_refusal_retry_cta),
                                        onRetryClick = { onResubmitRefusedStudy(study) },
                                        onDeleteClick = { studyPendingDelete = study },
                                        testTagPrefix = "home_my_study_mod_${study.id}"
                                    )
                                }
                                myExpiredStudies.forEach { study ->
                                    PublicationExpiredOwnerOverlay(
                                        onReactivate = { onResubmitRefusedStudy(study) },
                                        onRetire = { studyPendingDelete = study },
                                        cornerShape = RoundedCornerShape(16.dp),
                                        tagSuffix = "study_mine_${study.id}"
                                    ) {
                                        ProfessionalStudyCard(
                                            study = study,
                                            isMine = true,
                                            onDownloadCv = {},
                                            onDeleteOwn = {},
                                            onPreviewPhoto = {},
                                            onMessageClick = {},
                                            onWhatsappClick = {},
                                            onCallClick = {}
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section header & search bar for validated public profiles
                    item(key = "prof_study_validated_header") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.pureWhite,
                            border = BorderStroke(1.2.dp, colors.peachBorder),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prof_study_profiles_container")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = Color(0xFFFFEFE3),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = colors.brandOrange,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.prof_study_profiles_header),
                                            color = colors.inkBlack,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 17.5.sp
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                HorizontalDivider(color = colors.peachBorder.copy(alpha = 0.55f))
                                Box(modifier = Modifier.padding(12.dp)) {
                                    StudyProfilesSearchBar(
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = { searchQuery = it },
                                        testTag = "prof_study_search_input"
                                    )
                                }
                            }
                        }
                    }

                    when (publicStudiesState) {
                        is StreamUiState.Loading -> {
                            item(key = "prof_study_loading") {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp)
                                ) {
                                    CircularProgressIndicator(color = colors.brandOrange)
                                }
                            }
                        }

                        is StreamUiState.Error -> {
                            item(key = "prof_study_error") {
                                Text(
                                    text = publicStudiesState.message,
                                    color = colors.errorText,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                )
                            }
                        }

                        is StreamUiState.Success -> {
                            val cleanQuery = searchQuery.trim().lowercase()
                            val filteredStudies = if (cleanQuery.isEmpty()) {
                                publicStudiesState.data
                            } else {
                                publicStudiesState.data.filter { s ->
                                    s.fullName.lowercase().contains(cleanQuery) ||
                                        s.studyField.lowercase().contains(cleanQuery) ||
                                        s.institution.lowercase().contains(cleanQuery) ||
                                        s.educationLevel.lowercase().contains(cleanQuery) ||
                                        s.specialty.lowercase().contains(cleanQuery) ||
                                        s.skills.lowercase().contains(cleanQuery) ||
                                        s.city.lowercase().contains(cleanQuery)
                                }
                            }

                            if (filteredStudies.isEmpty()) {
                                item(key = "prof_study_empty") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.peachFill,
                                        border = BorderStroke(1.dp, colors.peachBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("prof_study_empty_card")
                                    ) {
                                        Text(
                                            text = if (publicStudiesState.data.isEmpty()) {
                                                stringResource(R.string.prof_study_empty_validated)
                                            } else {
                                                stringResource(R.string.apercu_empty_search)
                                            },
                                            color = colors.cardSubtitle,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            modifier = Modifier.padding(18.dp)
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = filteredStudies,
                                    key = { it.id.ifBlank { it.fullName + it.phoneWhatsapp } }
                                ) { study ->
                                    val isMine = currentUserId.isNotBlank() && study.ownerUid == currentUserId
                                    val isStudyExpired = study.isExpired(nowMs)
                                    val existingConv = if (currentUserId.isBlank()) null else {
                                        conversations.firstOrNull { conv ->
                                            study.ownerUid in conv.participantUids &&
                                                currentUserId in conv.participantUids
                                        }
                                    }
                                    val targetPhone = study.phoneWhatsapp.ifBlank { study.ownerPhone }
                                    if (isStudyExpired) {
                                        PublicationExpiredPublicOverlay(
                                            cornerShape = RoundedCornerShape(16.dp),
                                            tagSuffix = "study_pub_${study.id}"
                                        ) {
                                            ProfessionalStudyCard(
                                                study = study,
                                                isMine = isMine,
                                                onDownloadCv = {},
                                                onDeleteOwn = {},
                                                onPreviewPhoto = {},
                                                onMessageClick = {},
                                                onWhatsappClick = {},
                                                onCallClick = {}
                                            )
                                        }
                                    } else {
                                        val localEdit = editedStudyDescriptions[study.id]
                                        val displayStudy = if (
                                            localEdit != null &&
                                            (study.description != localEdit.first || study.experiences != localEdit.second)
                                        ) {
                                            study.copy(
                                                description = localEdit.first,
                                                experiences = localEdit.second
                                            )
                                        } else {
                                            study
                                        }
                                        ProfessionalStudyCard(
                                            study = displayStudy,
                                            isMine = isMine,
                                            onDownloadCv = { onDownloadOrOpenCv(displayStudy) },
                                            onDeleteOwn = { studyPendingDelete = displayStudy },
                                            onPreviewPhoto = { req -> activePhotoPreview = req },
                                            onMessageClick = {
                                                if (isMine) {
                                                    onOpenInbox()
                                                } else if (existingConv != null) {
                                                    onOpenConversation(existingConv.id)
                                                } else {
                                                    studyMessageText = ""
                                                    studyForMessageComposer = displayStudy
                                                }
                                            },
                                            onWhatsappClick = {
                                                if (onOpenWhatsappPublication != null) {
                                                    onOpenWhatsappPublication(displayStudy.toWhatsappSharePayload())
                                                } else if (onOpenWhatsappWithTitle != null) {
                                                    val pubTitle = displayStudy.studyField
                                                        .ifBlank { displayStudy.specialty }
                                                        .ifBlank { displayStudy.fullName }
                                                    onOpenWhatsappWithTitle(targetPhone, pubTitle)
                                                } else {
                                                    onOpenWhatsapp(targetPhone)
                                                }
                                            },
                                            onCallClick = { onCallOwner(targetPhone) },
                                            onEditDescriptionClick = if (isMine && onUpdateStudyDescriptions != null) {
                                                { studyForEditDescription = displayStudy }
                                            } else {
                                                null
                                            },
                                            onBoostClick = {
                                                boostTargetPayload = displayStudy.toBoostPayload()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "prof_study_bottom_spacer") {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    val pendingDelete = studyPendingDelete
    if (pendingDelete != null) {
        if (pendingDelete.isExpired(nowMs)) {
            ExpiredPublicationDeleteConfirmationDialog(
                onConfirmDelete = {
                    studyPendingDelete = null
                    onDeleteStudy(pendingDelete)
                },
                onDismiss = { studyPendingDelete = null }
            )
        } else {
            ProfessionalStudyDeleteConfirmationDialog(
                study = pendingDelete,
                onDismiss = { studyPendingDelete = null },
                onConfirmDelete = {
                    studyPendingDelete = null
                    onDeleteStudy(pendingDelete)
                }
            )
        }
    }

    val photoPreview = activePhotoPreview
    if (photoPreview != null) {
        IndependentPhotoPreviewWindow(
            request = photoPreview,
            onDismiss = { activePhotoPreview = null }
        )
    }

    val composerStudy = studyForMessageComposer
    if (composerStudy != null) {
        AlertDialog(
            onDismissRequest = { if (!isSendingMessage) studyForMessageComposer = null },
            containerColor = colors.pureWhite,
            titleContentColor = colors.inkBlack,
            textContentColor = colors.inkBlack,
            title = {
                Text(
                    text = stringResource(R.string.prof_study_message_title, composerStudy.fullName),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = studyMessageText,
                        onValueChange = { studyMessageText = it },
                        placeholder = { Text(stringResource(R.string.prof_study_message_placeholder)) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            autoCorrectEnabled = true
                        ),
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.boutiqueBlue,
                            unfocusedBorderColor = colors.chatInputBorder,
                            focusedTextColor = colors.inkBlack,
                            unfocusedTextColor = colors.inkBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prof_study_message_input")
                    )
                    FrenchCorrectionSuggestionBar(
                        text = studyMessageText,
                        onApplyText = { studyMessageText = it },
                        testTagPrefix = "prof_study_message"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendMessageToOwner(composerStudy, studyMessageText) {
                            studyForMessageComposer = null
                            studyMessageText = ""
                        }
                    },
                    enabled = studyMessageText.trim().isNotEmpty() && !isSendingMessage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("prof_study_send_message_button")
                ) {
                    if (isSendingMessage) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.msg_send), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { studyForMessageComposer = null },
                    enabled = !isSendingMessage,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.apercu_detail_close), color = colors.inkBlack)
                }
            },
            modifier = Modifier.testTag("prof_study_message_dialog")
        )
    }

    val editStudy = studyForEditDescription
    if (editStudy != null && onUpdateStudyDescriptions != null) {
        EditPublicationDescriptionDialog(
            publicationTitle = editStudy.fullName,
            fields = listOf(
                EditableDescriptionField(
                    key = "description",
                    label = stringResource(R.string.detail_label_desc_presentation),
                    initialValue = editStudy.description,
                    minLength = 0,
                    maxLength = 1500,
                    minLines = 4
                ),
                EditableDescriptionField(
                    key = "experiences",
                    label = stringResource(R.string.prof_study_label_experiences),
                    initialValue = editStudy.experiences,
                    minLength = 0,
                    maxLength = 1500,
                    minLines = 3
                )
            ),
            onDismiss = { studyForEditDescription = null },
            onSave = { values, onDone ->
                val newDesc = values["description"].orEmpty()
                val newExp = values["experiences"].orEmpty()
                onUpdateStudyDescriptions(editStudy.id, newDesc, newExp) { ok ->
                    if (ok) {
                        editedStudyDescriptions = editedStudyDescriptions +
                            (editStudy.id to (newDesc.trim() to newExp.trim()))
                    }
                    onDone(ok)
                }
            }
        )
    }

    val currentBoostPayload = boostTargetPayload
    if (currentBoostPayload != null) {
        BoostPublicationDialog(
            payload = currentBoostPayload,
            onDismiss = { boostTargetPayload = null },
            onFeedback = onBoostFeedback,
            onSelectPlatform = onOpenBoostForm?.let { opener ->
                { platform -> opener(currentBoostPayload, platform) }
            }
        )
    }
}
