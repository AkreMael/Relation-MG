package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ImageCompressionHelper
import com.example.data.ModerationStatus
import com.example.data.ProfessionalStudyProfile
import com.example.ui.ProfessionalStudyFieldKey
import com.example.ui.ProfessionalStudyFormState
import com.example.ui.ProfessionalStudyOptions
import com.example.ui.StreamUiState
import com.example.ui.theme.LocalRelationColors

@Composable
fun ProfessionalStudyMenuBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customBannerBase64: String? = null
) {
    val colors = LocalRelationColors.current
    val customBitmap = remember(customBannerBase64) {
        if (!customBannerBase64.isNullOrBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(customBannerBase64)?.asImageBitmap()
        } else {
            null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag("prof_study_section_root")
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.pureWhite,
            shadowElevation = 6.dp,
            border = BorderStroke(1.5.dp, colors.pureWhite.copy(alpha = 0.9f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("banner_professional_study_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = Color(0xFF10203F),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.prof_study_section_title),
                        color = colors.pureWhite,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            letterSpacing = 0.3.sp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("prof_study_banner_title")
                    )
                }
                if (customBitmap != null) {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = stringResource(R.string.prof_study_section_title),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 5.2f)
                            .clickable(onClick = onClick)
                            .testTag("banner_professional_study")
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.banner_professional_study),
                        contentDescription = stringResource(R.string.prof_study_section_title),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 5.2f)
                            .clickable(onClick = onClick)
                            .testTag("banner_professional_study")
                    )
                }
            }
        }
    }
}

@Composable
fun ProfessionalStudyDeleteConfirmationDialog(
    study: ProfessionalStudyProfile,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val colors = LocalRelationColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.pureWhite,
        title = {
            Text(
                text = stringResource(R.string.apercu_delete_title),
                fontWeight = FontWeight.ExtraBold,
                color = colors.inkBlack
            )
        },
        text = {
            Text(
                text = "Voulez-vous supprimer définitivement le profil professionnel de ${study.fullName} ?",
                color = colors.cardSubtitle
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.errorBorder,
                    contentColor = colors.pureWhite
                ),
                modifier = Modifier.testTag("prof_study_confirm_delete_button")
            ) {
                Text(stringResource(R.string.apercu_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("prof_study_cancel_delete_button")
            ) {
                Text(stringResource(R.string.apercu_delete_cancel), color = colors.inkBlack)
            }
        }
    )
}

@Composable
fun ProfessionalStudyInlineFormCard(
    studyForm: ProfessionalStudyFormState,
    onCollapse: () -> Unit,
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
    onIncludeWhatsappChange: (Boolean) -> Unit = {},
    accountPhoneNumber: String = ""
) {
    val colors = LocalRelationColors.current
    val diplomaOptions = remember(studyForm.educationLevelOption) {
        ProfessionalStudyOptions.diplomaOptionsForLevel(studyForm.educationLevelOption)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.formNightBlueTop,
        border = BorderStroke(1.2.dp, colors.formNightBlueBottom.copy(alpha = 0.65f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prof_study_inline_form")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(nightBlueFormGradientBrush(colors))
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(220.dp)
                    .clipToBounds()
            ) {
                Image(
                    painter = painterResource(R.drawable.bg_orange_form),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.BottomCenter,
                    alpha = 0.24f,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to colors.formNightBlueMid,
                                0.45f to colors.formNightBlueMid.copy(alpha = 0.58f),
                                1.0f to colors.formNightBlueBottom.copy(alpha = 0.28f)
                            )
                        )
                )
            }

            CompositionLocalProvider(LocalIsNightBlueFormBackdrop provides true) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.prof_study_section_title),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onCollapse,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prof_study_collapse_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Réduire le formulaire",
                                tint = colors.pureWhite
                            )
                        }
                    }

                    if (studyForm.editingStudyId != null) {
                        ResubmitBanner(onCancelClick = onCancelEditRefused)
                    }

                    // Optional profile photo picker for the card portrait
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OptionalLabel(
                            text = "Photo de profil",
                            spokenText = stringResource(R.string.prof_study_photo_label),
                            audioTestTag = "prof_study_audio_photo"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val portraitBmp = remember(studyForm.photoBase64) {
                                if (studyForm.photoBase64.isNotBlank()) {
                                    ImageCompressionHelper.decodeBase64ToBitmap(studyForm.photoBase64)?.asImageBitmap()
                                } else null
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.pureWhite,
                                border = BorderStroke(1.2.dp, colors.fieldBorderDefault),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (portraitBmp != null) {
                                        Image(
                                            bitmap = portraitBmp,
                                            contentDescription = stringResource(R.string.prof_study_photo_label),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = colors.boutiqueBlue,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onPickPhoto,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.pureWhite,
                                    contentColor = colors.boutiqueBlue
                                ),
                                border = BorderStroke(1.2.dp, colors.fieldBorderDefault),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("prof_study_photo_pick")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = null,
                                    tint = colors.boutiqueBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.prof_study_photo_pick),
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (studyForm.photoBase64.isNotBlank()) {
                                TextButton(
                                    onClick = onClearPhoto,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("prof_study_photo_remove")
                                ) {
                                    Text(
                                        text = stringResource(R.string.prof_study_photo_remove),
                                        color = colors.formErrorTextLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

            // 1. Nom et prénom
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Nom et prénom",
                    spokenText = "Nom et prénom",
                    audioTestTag = "prof_study_audio_full_name"
                )
                PeachTextField(
                    value = studyForm.fullName,
                    onValueChange = onFullNameChange,
                    placeholder = stringResource(R.string.prof_study_placeholder_full_name),
                    isError = ProfessionalStudyFieldKey.FULL_NAME in studyForm.invalidFields,
                    errorMessage = stringResource(R.string.err_nom),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    testTag = "prof_study_input_full_name"
                )
            }

            // 2. Ville
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Ville",
                    spokenText = "Ville",
                    audioTestTag = "prof_study_audio_city"
                )
                PeachTextField(
                    value = studyForm.city,
                    onValueChange = onCityChange,
                    placeholder = stringResource(R.string.prof_study_placeholder_city),
                    isError = ProfessionalStudyFieldKey.CITY in studyForm.invalidFields,
                    errorMessage = stringResource(R.string.err_ville),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    enableCitySuggestions = true,
                    testTag = "prof_study_input_city"
                )
            }

            // 3. Numéro de téléphone / WhatsApp
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Numéro de téléphone / WhatsApp",
                    spokenText = "Numéro de téléphone ou WhatsApp",
                    audioTestTag = "prof_study_audio_phone"
                )
                PeachTextField(
                    value = studyForm.phoneWhatsapp,
                    onValueChange = onPhoneChange,
                    placeholder = stringResource(R.string.prof_study_placeholder_phone),
                    isError = ProfessionalStudyFieldKey.PHONE_WHATSAPP in studyForm.invalidFields,
                    errorMessage = stringResource(R.string.err_whatsapp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    testTag = "prof_study_input_phone"
                )
            }

            // 4. Niveau d'études (liste déroulante + précision si Autre)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Niveau d'études",
                    spokenText = "Niveau d'études",
                    audioTestTag = "prof_study_audio_level"
                )
                PeachDropdownField(
                    selectedValue = studyForm.educationLevelOption,
                    options = ProfessionalStudyOptions.EDUCATION_LEVEL_OPTIONS,
                    onOptionSelected = onEducationLevelOptionSelect,
                    placeholder = stringResource(R.string.prof_study_placeholder_level),
                    isError = ProfessionalStudyFieldKey.EDUCATION_LEVEL in studyForm.invalidFields &&
                        studyForm.educationLevelOption != ProfessionalStudyOptions.OTHER_OPTION,
                    errorMessage = stringResource(R.string.prof_study_err_level),
                    testTag = "prof_study_select_level"
                )
                AnimatedVisibility(
                    visible = studyForm.educationLevelOption == ProfessionalStudyOptions.OTHER_OPTION
                ) {
                    PeachTextField(
                        value = studyForm.educationLevelCustom,
                        onValueChange = onEducationLevelCustomChange,
                        placeholder = stringResource(R.string.prof_study_placeholder_level_other),
                        isError = ProfessionalStudyFieldKey.EDUCATION_LEVEL in studyForm.invalidFields,
                        errorMessage = stringResource(R.string.prof_study_err_level_other),
                        audioSpokenText = stringResource(R.string.prof_study_placeholder_level_other),
                        audioTestTag = "prof_study_audio_level_other",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        enableFrenchCorrection = true,
                        testTag = "prof_study_input_level_other"
                    )
                }
            }

            // 5. Série ou diplôme obtenu (adapté au niveau sélectionné + Autre)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Série ou diplôme obtenu",
                    spokenText = "Série ou diplôme obtenu",
                    audioTestTag = "prof_study_audio_diploma"
                )
                PeachDropdownField(
                    selectedValue = studyForm.diplomaOption,
                    options = diplomaOptions,
                    onOptionSelected = onDiplomaOptionSelect,
                    placeholder = stringResource(R.string.prof_study_placeholder_diploma),
                    isError = ProfessionalStudyFieldKey.DIPLOMA in studyForm.invalidFields &&
                        studyForm.diplomaOption != ProfessionalStudyOptions.OTHER_OPTION,
                    errorMessage = stringResource(R.string.prof_study_err_diploma),
                    testTag = "prof_study_select_diploma"
                )
                AnimatedVisibility(
                    visible = studyForm.diplomaOption == ProfessionalStudyOptions.OTHER_OPTION
                ) {
                    PeachTextField(
                        value = studyForm.diplomaCustom,
                        onValueChange = onDiplomaCustomChange,
                        placeholder = stringResource(R.string.prof_study_placeholder_diploma_other),
                        isError = ProfessionalStudyFieldKey.DIPLOMA in studyForm.invalidFields,
                        errorMessage = stringResource(R.string.prof_study_err_diploma_other),
                        audioSpokenText = stringResource(R.string.prof_study_placeholder_diploma_other),
                        audioTestTag = "prof_study_audio_diploma_other",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        enableFrenchCorrection = true,
                        testTag = "prof_study_input_diploma_other"
                    )
                }
            }

            // 6. Domaine d'études ou de formation (liste déroulante + précision si Autre)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Domaine d'études ou de formation",
                    spokenText = "Domaine d'études ou de formation",
                    audioTestTag = "prof_study_audio_study_field"
                )
                PeachDropdownField(
                    selectedValue = studyForm.studyFieldOption,
                    options = ProfessionalStudyOptions.STUDY_FIELD_OPTIONS,
                    onOptionSelected = onStudyFieldOptionSelect,
                    placeholder = stringResource(R.string.prof_study_placeholder_study_field),
                    isError = ProfessionalStudyFieldKey.STUDY_FIELD in studyForm.invalidFields &&
                        studyForm.studyFieldOption != ProfessionalStudyOptions.OTHER_OPTION,
                    errorMessage = stringResource(R.string.prof_study_err_study_field),
                    testTag = "prof_study_select_study_field"
                )
                AnimatedVisibility(
                    visible = studyForm.studyFieldOption == ProfessionalStudyOptions.OTHER_OPTION
                ) {
                    PeachTextField(
                        value = studyForm.studyFieldCustom,
                        onValueChange = onStudyFieldCustomChange,
                        placeholder = stringResource(R.string.prof_study_placeholder_study_field_other),
                        isError = ProfessionalStudyFieldKey.STUDY_FIELD in studyForm.invalidFields,
                        errorMessage = stringResource(R.string.prof_study_err_study_field_other),
                        audioSpokenText = stringResource(R.string.prof_study_placeholder_study_field_other),
                        audioTestTag = "prof_study_audio_study_field_other",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        enableFrenchCorrection = true,
                        testTag = "prof_study_input_study_field_other"
                    )
                }
            }

            // 7. Établissement fréquenté (saisie libre)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Établissement fréquenté",
                    spokenText = "Établissement fréquenté",
                    audioTestTag = "prof_study_audio_institution"
                )
                PeachTextField(
                    value = studyForm.institution,
                    onValueChange = onInstitutionChange,
                    placeholder = stringResource(R.string.prof_study_placeholder_institution),
                    isError = ProfessionalStudyFieldKey.INSTITUTION in studyForm.invalidFields,
                    errorMessage = stringResource(R.string.toast_fill_required),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    enableFrenchCorrection = true,
                    testTag = "prof_study_input_institution"
                )
            }

            // 8. Spécialité ou domaine professionnel (champ distinct)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "Spécialité ou domaine professionnel",
                    spokenText = "Spécialité ou domaine professionnel",
                    audioTestTag = "prof_study_audio_specialty"
                )
                PeachTextField(
                    value = studyForm.specialty,
                    onValueChange = onSpecialtyChange,
                    placeholder = stringResource(R.string.prof_study_placeholder_specialty),
                    isError = ProfessionalStudyFieldKey.SPECIALTY in studyForm.invalidFields,
                    errorMessage = stringResource(R.string.toast_fill_required),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    enableFrenchCorrection = true,
                    testTag = "prof_study_input_specialty"
                )
            }

            // 9. Expériences professionnelles (facultatif)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionalLabel(
                    text = "Expériences professionnelles",
                    spokenText = "Expériences professionnelles",
                    audioTestTag = "prof_study_audio_experiences"
                )
                PeachTextField(
                    value = studyForm.experiences,
                    onValueChange = onExperiencesChange,
                    placeholder = stringResource(R.string.prof_study_placeholder_experiences),
                    isMultiline = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    enableFrenchCorrection = true,
                    testTag = "prof_study_input_experiences"
                )
            }

            // 11. JOINDRE MON CV (PDF ou image, obligatoire)
            val isCvError = ProfessionalStudyFieldKey.CV in studyForm.invalidFields
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RequiredLabel(
                    text = "JOINDRE MON CV",
                    spokenText = "Joindre mon CV au format PDF ou image",
                    audioTestTag = "prof_study_audio_cv"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.pureWhite,
                    border = BorderStroke(
                        width = if (isCvError) 1.8.dp else 1.2.dp,
                        color = if (isCvError) colors.errorBorder else colors.dropzoneWhiteBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Button(
                            onClick = onPickCv,
                            enabled = !studyForm.isReadingCv,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.boutiqueBlue,
                                contentColor = colors.pureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("prof_study_join_cv_button")
                        ) {
                            if (studyForm.isReadingCv) {
                                CircularProgressIndicator(
                                    color = colors.pureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = stringResource(
                                    if (studyForm.hasCvAttached) R.string.prof_study_change_cv_button
                                    else R.string.prof_study_join_cv_button
                                ),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Text(
                            text = stringResource(R.string.prof_study_cv_hint),
                            color = colors.dropzoneWhiteNote,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            )
                        )

                        if (studyForm.hasCvAttached) {
                            val isPdf = studyForm.cvMimeType == "application/pdf" ||
                                studyForm.cvFileName.endsWith(".pdf", ignoreCase = true)
                            val sizeKb = ((studyForm.cvSizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.pureWhite,
                                border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("prof_study_attached_cv_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = if (isPdf) colors.errorText else colors.boutiqueBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = studyForm.cvFileName,
                                            color = colors.inkBlack,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${stringResource(R.string.prof_study_cv_attached_badge)} · $sizeKb Ko",
                                            color = colors.greenDark,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = onClearCv,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("prof_study_remove_cv_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Retirer le CV",
                                            tint = colors.errorText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (isCvError) {
                    Text(
                        text = stringResource(R.string.prof_study_cv_missing_err),
                        color = colors.formErrorTextLight,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val displayAccountPhone = accountPhoneNumber.ifBlank { studyForm.phoneWhatsapp }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.pureWhite,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onIncludeWhatsappChange(!studyForm.includeWhatsapp) }
                    ) {
                        Checkbox(
                            checked = studyForm.includeWhatsapp,
                            onCheckedChange = onIncludeWhatsappChange,
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.whatsappGreen,
                                uncheckedColor = colors.inkBlack,
                                checkmarkColor = colors.pureWhite
                            ),
                            modifier = Modifier.testTag("prof_study_whatsapp_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.whatsapp_call_option_checkbox),
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.whatsapp_call_option_checkbox),
                            testTag = "prof_study_audio_whatsapp_option"
                        )
                    }
                    if (displayAccountPhone.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.boutique_whatsapp_account_number, displayAccountPhone),
                            color = colors.cardSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onSubmitClick,
                enabled = !studyForm.isPublishing && !studyForm.isReadingCv,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.greenDark,
                    contentColor = colors.pureWhite
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("prof_study_submit_button")
            ) {
                Text(
                    text = stringResource(R.string.prof_study_submit_cta_format, studyForm.totalFeeCfa),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp
                    ),
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        }
        }
    }
}

@Composable
fun StudyProfilesSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    testTag: String
) {
    val colors = LocalRelationColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.searchBarBg,
        border = BorderStroke(1.dp, colors.peachBorder),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.cd_search),
                tint = colors.inkBlack,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.prof_study_search_placeholder),
                        color = colors.recapLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp)
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(colors.inkBlack),
                    textStyle = TextStyle(
                        color = colors.inkBlack,
                        fontSize = 14.5.sp,
                        fontFamily = MaterialTheme.typography.bodyMedium.fontFamily
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.apercu_detail_close),
                        tint = colors.inkBlack,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ProfessionalStudyCard(
    study: ProfessionalStudyProfile,
    isMine: Boolean,
    onDownloadCv: () -> Unit,
    onDeleteOwn: () -> Unit,
    onPreviewPhoto: (PhotoPreviewRequest) -> Unit,
    onMessageClick: () -> Unit = {},
    onWhatsappClick: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onEditDescriptionClick: (() -> Unit)? = null,
    onBoostClick: (() -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    val portraitBmp = remember(study.photoBase64) {
        if (study.photoBase64.isNotBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(study.photoBase64)?.asImageBitmap()
        } else null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.pureWhite,
        border = BorderStroke(1.3.dp, colors.brandOrange.copy(alpha = 0.78f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prof_study_card_${study.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            if (isMine && onBoostClick != null) {
                DiscreetTopBoostButton(
                    onClick = onBoostClick,
                    testTag = "boost_publication_button_study_${study.id}"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Left portrait with green verified check circle at bottom-right
                Box(
                    modifier = Modifier
                        .size(width = 84.dp, height = 102.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE7EFFA))
                        .border(1.dp, colors.peachBorder, RoundedCornerShape(12.dp))
                        .clickable(enabled = study.photoBase64.isNotBlank()) {
                            onPreviewPhoto(
                                PhotoPreviewRequest(
                                    itemId = study.id,
                                    title = study.fullName,
                                    photos = listOf(study.photoBase64),
                                    initialPage = 0
                                )
                            )
                        }
                ) {
                    if (portraitBmp != null) {
                        Image(
                            bitmap = portraitBmp,
                            contentDescription = study.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = study.fullName,
                                tint = colors.boutiqueBlue,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1DB954))
                            .border(1.5.dp, colors.pureWhite, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Right column: Name + Download CV button + structured fields
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = study.fullName,
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp,
                                lineHeight = 20.sp
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onDownloadCv,
                            enabled = study.cvDataBase64.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.boutiqueBlue,
                                contentColor = colors.pureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("prof_study_download_cv_${study.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.prof_study_download_cv_cta),
                                fontSize = 10.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    StudyDetailLine(
                        icon = Icons.Rounded.School,
                        iconTint = Color(0xFF2B3A4B),
                        label = "Domaine",
                        value = study.studyField
                    )
                    StudyDetailLine(
                        icon = Icons.Rounded.AccountBalance,
                        iconTint = Color(0xFF5D6B7A),
                        label = "Établissement",
                        value = study.institution
                    )
                    StudyDetailLine(
                        icon = Icons.Rounded.Star,
                        iconTint = Color(0xFFF5A623),
                        label = "Niveau",
                        value = study.educationLevel
                    )
                    StudyDetailLine(
                        icon = Icons.Rounded.WorkOutline,
                        iconTint = colors.boutiqueBlue,
                        label = "Spécialité",
                        value = study.specialty
                    )
                    if (study.skills.isNotBlank()) {
                        StudyDetailLine(
                            icon = Icons.Rounded.Psychology,
                            iconTint = Color(0xFF5A6577),
                            label = "Compétences",
                            value = study.skills
                        )
                    }
                    StudyDetailLine(
                        icon = Icons.Rounded.LocationOn,
                        iconTint = colors.locationPinRed,
                        label = "Ville",
                        value = study.city
                    )
                }
            }

            if (study.experiences.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.peachFill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkOutline,
                            contentDescription = null,
                            tint = colors.brandOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Expériences : ${study.experiences}",
                            color = colors.inkBlack,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            if (study.description.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = colors.cardSubtitle,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = study.description,
                        color = colors.cardSubtitle,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFD9F7DF),
                    modifier = Modifier.testTag("prof_study_validated_badge_${study.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF1A8F44),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.prof_study_validated_badge),
                            color = Color(0xFF156D34),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onMessageClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("prof_study_message_button_${study.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = stringResource(R.string.cd_contact_message),
                            tint = colors.boutiqueBlue,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    if (study.showWhatsapp) {
                        IconButton(
                            onClick = onWhatsappClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prof_study_whatsapp_button_${study.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.whatsappGreen,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubble,
                                        contentDescription = stringResource(R.string.cd_contact_whatsapp),
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onCallClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prof_study_call_button_${study.id}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.pureBlack,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = stringResource(R.string.cd_contact_call),
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isMine && onEditDescriptionClick != null) {
                        EditDescriptionSmallIconButton(
                            onClick = onEditDescriptionClick,
                            testTag = "prof_study_edit_description_${study.id}"
                        )
                    }

                    if (isMine) {
                        IconButton(
                            onClick = onDeleteOwn,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prof_study_delete_own_${study.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.apercu_delete_confirm),
                                tint = colors.errorText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyDetailLine(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String
) {
    val colors = LocalRelationColors.current
    if (value.isBlank()) return
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(14.dp)
        )
        Text(
            text = "$label : $value",
            color = colors.inkBlack,
            fontSize = 12.5.sp,
            lineHeight = 16.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}
