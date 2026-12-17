package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoutiqueCategory
import com.example.data.ImmobilierTransactionMode
import com.example.data.PartnerPublicProfile
import com.example.ui.components.BackPillButton
import com.example.ui.components.LocalIsNightBlueFormBackdrop
import com.example.ui.components.OptionalLabel
import com.example.ui.components.OptionalPartnerSelectorSection
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.PeachDropdownField
import com.example.ui.components.PeachTextField
import com.example.ui.components.PhotoDropzoneAndGrid
import com.example.ui.components.RequiredLabel
import com.example.ui.components.ResubmitBanner
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.theme.LocalRelationColors

@Composable
fun BoutiqueFormScreen(
    boutiqueForm: BoutiqueFormState,
    accountPhoneNumber: String,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onPropertyTypeSelect: (String) -> Unit,
    onTransactionModeSelect: (ImmobilierTransactionMode) -> Unit,
    onLocationChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onIncludeWhatsappChange: (Boolean) -> Unit,
    onPublishClick: () -> Unit,
    onHasPassageChange: (Boolean) -> Unit = {},
    onPassagePriceChange: (String) -> Unit = {},
    onHasJourneeChange: (Boolean) -> Unit = {},
    onJourneePriceChange: (String) -> Unit = {},
    onServicesInfoChange: (String) -> Unit = {},
    onLocationLinkChange: (String) -> Unit = {},
    onSocialLinkChange: (String) -> Unit = {},
    onCancelEditRefusedListing: () -> Unit = {},
    publicPartnersState: StreamUiState<List<PartnerPublicProfile>> = StreamUiState.Success(emptyList()),
    onSelectPartner: (PartnerPublicProfile) -> Unit = {},
    onClearPartner: () -> Unit = {},
    currentUserId: String = "",
    excludedPartnerIds: Set<String> = emptySet()
) {
    val colors = LocalRelationColors.current
    val scrollState = rememberScrollState()
    val category = boutiqueForm.activeCategory
    val propertyTypes = stringArrayResource(R.array.boutique_immobilier_types).toList()

    val screenTitle = when (category) {
        BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_cat_affiches)
        BoutiqueCategory.LOCATION -> stringResource(R.string.boutique_cat_location)
        BoutiqueCategory.VENTE -> stringResource(R.string.boutique_cat_vente)
        BoutiqueCategory.IMMOBILIER -> stringResource(R.string.boutique_cat_immobilier)
        BoutiqueCategory.RESIDENCE -> stringResource(R.string.boutique_cat_residence)
        BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_cat_hotel)
        BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_cat_restaurant)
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
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp)
                .padding(top = 18.dp, bottom = 52.dp)
        ) {
            BackPillButton(onClick = onBack)

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = screenTitle,
                color = colors.pureWhite,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                modifier = Modifier.testTag("boutique_form_title")
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (boutiqueForm.editingListingId != null) {
                ResubmitBanner(
                    onCancelClick = onCancelEditRefusedListing,
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            }

            if (category == BoutiqueCategory.IMMOBILIER) {
                RequiredLabel(text = stringResource(R.string.boutique_label_immo_type))
                Spacer(modifier = Modifier.height(8.dp))
                PeachDropdownField(
                    selectedValue = boutiqueForm.propertyType,
                    options = propertyTypes,
                    placeholder = stringResource(R.string.boutique_placeholder_immo_type),
                    onOptionSelected = onPropertyTypeSelect,
                    isError = BoutiqueFieldKey.PROPERTY_TYPE in boutiqueForm.invalidFields,
                    errorMessage = stringResource(R.string.boutique_err_property_type),
                    testTag = "boutique_select_property_type"
                )

                Spacer(modifier = Modifier.height(15.dp))

                RequiredLabel(text = stringResource(R.string.boutique_label_immo_choice))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ImmobilierChoiceButton(
                        label = stringResource(R.string.boutique_choice_louer),
                        selected = boutiqueForm.transactionMode == ImmobilierTransactionMode.A_LOUER,
                        onClick = { onTransactionModeSelect(ImmobilierTransactionMode.A_LOUER) },
                        testTag = "boutique_choice_louer",
                        modifier = Modifier.weight(1f)
                    )
                    ImmobilierChoiceButton(
                        label = stringResource(R.string.boutique_choice_vendre),
                        selected = boutiqueForm.transactionMode == ImmobilierTransactionMode.A_VENDRE,
                        onClick = { onTransactionModeSelect(ImmobilierTransactionMode.A_VENDRE) },
                        testTag = "boutique_choice_vendre",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(15.dp))
            }

            val titleLabel = when (category) {
                BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_label_affiche_title)
                BoutiqueCategory.LOCATION -> stringResource(R.string.boutique_label_location_name)
                BoutiqueCategory.VENTE -> stringResource(R.string.boutique_label_vente_name)
                BoutiqueCategory.IMMOBILIER -> stringResource(R.string.boutique_label_immo_title)
                BoutiqueCategory.RESIDENCE -> stringResource(R.string.boutique_label_residence_name)
                BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_label_hotel_name)
                BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_label_restaurant_name)
            }
            val titlePlaceholder = when (category) {
                BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_placeholder_affiche_title)
                BoutiqueCategory.LOCATION -> stringResource(R.string.boutique_placeholder_location_name)
                BoutiqueCategory.VENTE -> stringResource(R.string.boutique_placeholder_vente_name)
                BoutiqueCategory.IMMOBILIER -> stringResource(R.string.boutique_placeholder_immo_title)
                BoutiqueCategory.RESIDENCE -> stringResource(R.string.boutique_placeholder_residence_name)
                BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_placeholder_hotel_name)
                BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_placeholder_restaurant_name)
            }

            RequiredLabel(text = titleLabel)
            Spacer(modifier = Modifier.height(8.dp))
            PeachTextField(
                value = boutiqueForm.title,
                onValueChange = onTitleChange,
                placeholder = titlePlaceholder,
                isError = BoutiqueFieldKey.TITLE in boutiqueForm.invalidFields,
                errorMessage = stringResource(R.string.boutique_err_title),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                enableFrenchCorrection = true,
                testTag = "boutique_input_title"
            )

            if (category == BoutiqueCategory.RESIDENCE || category == BoutiqueCategory.HOTEL) {
                Spacer(modifier = Modifier.height(15.dp))
                StayFormulasSection(
                    isResidence = category == BoutiqueCategory.RESIDENCE,
                    hasPassage = boutiqueForm.hasPassage,
                    passagePrice = boutiqueForm.passagePrice,
                    hasJournee = boutiqueForm.hasJournee,
                    journeePrice = boutiqueForm.journeePrice,
                    passagePriceError = BoutiqueFieldKey.PASSAGE_PRICE in boutiqueForm.invalidFields,
                    journeePriceError = BoutiqueFieldKey.JOURNEE_PRICE in boutiqueForm.invalidFields,
                    onHasPassageChange = onHasPassageChange,
                    onPassagePriceChange = onPassagePriceChange,
                    onHasJourneeChange = onHasJourneeChange,
                    onJourneePriceChange = onJourneePriceChange
                )
            } else if (category != BoutiqueCategory.AFFICHES) {
                Spacer(modifier = Modifier.height(15.dp))
                val priceLabel = when (category) {
                    BoutiqueCategory.LOCATION -> stringResource(R.string.boutique_label_location_price)
                    BoutiqueCategory.VENTE -> stringResource(R.string.boutique_label_vente_price)
                    BoutiqueCategory.IMMOBILIER -> {
                        if (boutiqueForm.transactionMode == ImmobilierTransactionMode.A_VENDRE) {
                            stringResource(R.string.boutique_label_vente_price)
                        } else {
                            stringResource(R.string.boutique_label_location_price)
                        }
                    }
                    BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_label_restaurant_tarifs)
                    else -> ""
                }
                val pricePlaceholder = when {
                    category == BoutiqueCategory.RESTAURANT -> {
                        stringResource(R.string.boutique_placeholder_restaurant_tarifs)
                    }
                    category == BoutiqueCategory.VENTE ||
                        (category == BoutiqueCategory.IMMOBILIER &&
                            boutiqueForm.transactionMode == ImmobilierTransactionMode.A_VENDRE) -> {
                        stringResource(R.string.boutique_placeholder_vente_price)
                    }
                    else -> stringResource(R.string.boutique_placeholder_location_price)
                }

                RequiredLabel(text = priceLabel)
                Spacer(modifier = Modifier.height(8.dp))
                PeachTextField(
                    value = boutiqueForm.priceText,
                    onValueChange = onPriceChange,
                    placeholder = pricePlaceholder,
                    isError = BoutiqueFieldKey.PRICE in boutiqueForm.invalidFields,
                    errorMessage = stringResource(R.string.boutique_err_price),
                    showCfaSuffix = true,
                    testTag = "boutique_input_price"
                )
            }

            if (category == BoutiqueCategory.IMMOBILIER ||
                category == BoutiqueCategory.RESIDENCE ||
                category == BoutiqueCategory.HOTEL
            ) {
                Spacer(modifier = Modifier.height(15.dp))
                val locLabel = if (category == BoutiqueCategory.IMMOBILIER) {
                    stringResource(R.string.boutique_label_immo_location)
                } else {
                    stringResource(R.string.boutique_label_residence_location)
                }
                val locPlaceholder = if (category == BoutiqueCategory.IMMOBILIER) {
                    stringResource(R.string.boutique_placeholder_immo_location)
                } else {
                    stringResource(R.string.boutique_placeholder_residence_location)
                }
                val locError = if (category == BoutiqueCategory.IMMOBILIER) {
                    stringResource(R.string.boutique_err_location)
                } else {
                    stringResource(R.string.boutique_err_residence_location)
                }
                RequiredLabel(text = locLabel)
                Spacer(modifier = Modifier.height(8.dp))
                PeachTextField(
                    value = boutiqueForm.location,
                    onValueChange = onLocationChange,
                    placeholder = locPlaceholder,
                    isError = BoutiqueFieldKey.LOCATION in boutiqueForm.invalidFields,
                    errorMessage = locError,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    enableCitySuggestions = true,
                    enableFrenchCorrection = true,
                    testTag = "boutique_input_location"
                )
            }

            Spacer(modifier = Modifier.height(15.dp))

            val descLabel = when (category) {
                BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_label_affiche_desc)
                BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_label_hotel_desc)
                else -> stringResource(R.string.boutique_label_description)
            }
            val descPlaceholder = when (category) {
                BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_placeholder_affiche_desc)
                BoutiqueCategory.RESIDENCE -> stringResource(R.string.boutique_placeholder_residence_desc)
                BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_placeholder_hotel_desc)
                BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_placeholder_restaurant_desc)
                else -> stringResource(R.string.boutique_placeholder_description)
            }

            RequiredLabel(text = descLabel)
            Spacer(modifier = Modifier.height(8.dp))
            PeachTextField(
                value = boutiqueForm.description,
                onValueChange = onDescriptionChange,
                placeholder = descPlaceholder,
                isMultiline = true,
                isError = BoutiqueFieldKey.DESCRIPTION in boutiqueForm.invalidFields,
                errorMessage = stringResource(R.string.boutique_err_description),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                enableFrenchCorrection = true,
                testTag = "boutique_input_description"
            )

            if (category == BoutiqueCategory.HOTEL) {
                Spacer(modifier = Modifier.height(15.dp))
                RequiredLabel(text = stringResource(R.string.boutique_label_hotel_services))
                Spacer(modifier = Modifier.height(8.dp))
                PeachTextField(
                    value = boutiqueForm.servicesInfo,
                    onValueChange = onServicesInfoChange,
                    placeholder = stringResource(R.string.boutique_placeholder_hotel_services),
                    isMultiline = true,
                    isError = BoutiqueFieldKey.SERVICES_INFO in boutiqueForm.invalidFields,
                    errorMessage = stringResource(R.string.boutique_err_hotel_services),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    enableFrenchCorrection = true,
                    testTag = "boutique_input_services_info"
                )
            }

            Spacer(modifier = Modifier.height(15.dp))

            val photoLabel = when (category) {
                BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_label_affiche_photos)
                BoutiqueCategory.IMMOBILIER,
                BoutiqueCategory.RESIDENCE,
                BoutiqueCategory.HOTEL,
                BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_label_photos_max3)
                BoutiqueCategory.LOCATION, BoutiqueCategory.VENTE -> {
                    stringResource(R.string.boutique_label_photos_max2)
                }
            }
            val dropzoneTitle = when (category) {
                BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_dropzone_affiche_title)
                BoutiqueCategory.IMMOBILIER,
                BoutiqueCategory.RESIDENCE,
                BoutiqueCategory.HOTEL,
                BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_dropzone_max3_title)
                BoutiqueCategory.LOCATION, BoutiqueCategory.VENTE -> {
                    stringResource(R.string.boutique_dropzone_max2_title)
                }
            }
            val dropzoneNote = if (category.maxPhotos == 3) {
                stringResource(R.string.boutique_dropzone_max3_note)
            } else {
                stringResource(R.string.boutique_dropzone_max2_note)
            }

            RequiredLabel(text = photoLabel)
            Spacer(modifier = Modifier.height(8.dp))
            PhotoDropzoneAndGrid(
                photos = boutiqueForm.photos,
                onPickPhotos = onPickPhotos,
                onRemovePhoto = onRemovePhoto,
                isError = BoutiqueFieldKey.PHOTOS in boutiqueForm.invalidFields,
                errorMessage = stringResource(R.string.boutique_err_photos),
                maxPhotos = category.maxPhotos,
                titleText = dropzoneTitle,
                noteText = dropzoneNote,
                testTagPrefix = "boutique"
            )

            Spacer(modifier = Modifier.height(15.dp))

            OptionalLabel(
                text = stringResource(R.string.label_location_link),
                spokenText = stringResource(R.string.label_location_link),
                audioTestTag = "boutique_audio_location_link"
            )
            Spacer(modifier = Modifier.height(8.dp))
            PeachTextField(
                value = boutiqueForm.locationLink,
                onValueChange = onLocationLinkChange,
                placeholder = stringResource(R.string.placeholder_location_link),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Uri
                ),
                testTag = "boutique_input_location_link"
            )

            Spacer(modifier = Modifier.height(14.dp))

            OptionalLabel(
                text = stringResource(R.string.label_social_link),
                spokenText = stringResource(R.string.label_social_link),
                audioTestTag = "boutique_audio_social_link"
            )
            Spacer(modifier = Modifier.height(8.dp))
            PeachTextField(
                value = boutiqueForm.socialLink,
                onValueChange = onSocialLinkChange,
                placeholder = stringResource(R.string.placeholder_social_link),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Uri
                ),
                testTag = "boutique_input_social_link"
            )

            Spacer(modifier = Modifier.height(16.dp))

            OptionalPartnerSelectorSection(
                publicPartnersState = publicPartnersState,
                selectedPartnerId = boutiqueForm.selectedPartnerId,
                selectedPartnerName = boutiqueForm.selectedPartnerName,
                selectedPartnerLogo = boutiqueForm.selectedPartnerLogo,
                onSelectPartner = onSelectPartner,
                onClearPartner = onClearPartner,
                currentUserId = currentUserId,
                excludedPartnerIds = excludedPartnerIds,
                useWhiteCardChrome = true,
                testTagPrefix = "boutique"
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.pureWhite,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onIncludeWhatsappChange(!boutiqueForm.includeWhatsapp) }
                    ) {
                        Checkbox(
                            checked = boutiqueForm.includeWhatsapp,
                            onCheckedChange = onIncludeWhatsappChange,
                            colors = CheckboxDefaults.colors(
                                checkedColor = colors.whatsappGreen,
                                uncheckedColor = colors.inkBlack,
                                checkmarkColor = colors.pureWhite
                            ),
                            modifier = Modifier.testTag("boutique_whatsapp_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.boutique_whatsapp_checkbox),
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        SmallWhiteAudioIcon(
                            spokenText = stringResource(R.string.boutique_whatsapp_checkbox),
                            testTag = "boutique_audio_whatsapp_option"
                        )
                    }

                    if (accountPhoneNumber.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.boutique_whatsapp_account_number, accountPhoneNumber),
                            color = colors.cardSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.boutiqueBlue.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.boutique_tarif_label, boutiqueForm.totalFeeCfa),
                            color = colors.boutiqueBlue,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            ),
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("boutique_form_tarif_text")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onPublishClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.boutiqueBlue,
                    contentColor = colors.pureWhite
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 2.dp
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("boutique_publish_button")
            ) {
                Text(
                    text = stringResource(R.string.boutique_publish_cta),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun ImmobilierChoiceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.boutiqueBlue else colors.pureWhite,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) colors.pureWhite else colors.fieldBorderDefault
        ),
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                color = if (selected) colors.pureWhite else colors.inkBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp
                )
            )
        }
    }
}

@Composable
private fun StayFormulasSection(
    isResidence: Boolean,
    hasPassage: Boolean,
    passagePrice: String,
    hasJournee: Boolean,
    journeePrice: String,
    passagePriceError: Boolean,
    journeePriceError: Boolean,
    onHasPassageChange: (Boolean) -> Unit,
    onPassagePriceChange: (String) -> Unit,
    onHasJourneeChange: (Boolean) -> Unit,
    onJourneePriceChange: (String) -> Unit
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    val secondOptionLabel = if (isResidence) {
        stringResource(R.string.boutique_checkbox_nue_nuit)
    } else {
        stringResource(R.string.boutique_checkbox_journee)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.boutique_label_formulas_section),
                color = if (isNightBlue) colors.pureWhite else colors.inkBlack,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 21.sp
                ),
                modifier = Modifier.weight(1f, fill = false)
            )
            SmallWhiteAudioIcon(
                spokenText = stringResource(R.string.boutique_label_formulas_section),
                testTag = "boutique_audio_formulas_section"
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.pureWhite,
            border = BorderStroke(1.dp, colors.fieldBorderDefault),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            CompositionLocalProvider(LocalIsNightBlueFormBackdrop provides false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onHasPassageChange(!hasPassage) }
                        .testTag("boutique_checkbox_passage")
                ) {
                    Checkbox(
                        checked = hasPassage,
                        onCheckedChange = onHasPassageChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.boutiqueBlue,
                            uncheckedColor = colors.inkBlack,
                            checkmarkColor = colors.pureWhite
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.boutique_checkbox_passage),
                        color = colors.inkBlack,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    SmallWhiteAudioIcon(
                        spokenText = stringResource(R.string.boutique_checkbox_passage),
                        testTag = "boutique_audio_passage_option"
                    )
                }

                if (hasPassage) {
                    Spacer(modifier = Modifier.height(8.dp))
                    RequiredLabel(text = stringResource(R.string.boutique_label_passage_price))
                    Spacer(modifier = Modifier.height(6.dp))
                    PeachTextField(
                        value = passagePrice,
                        onValueChange = onPassagePriceChange,
                        placeholder = stringResource(R.string.boutique_placeholder_passage_price),
                        isError = passagePriceError,
                        errorMessage = stringResource(R.string.boutique_err_passage_price),
                        showCfaSuffix = true,
                        testTag = "boutique_input_passage_price"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onHasJourneeChange(!hasJournee) }
                        .testTag("boutique_checkbox_journee")
                ) {
                    Checkbox(
                        checked = hasJournee,
                        onCheckedChange = onHasJourneeChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.boutiqueBlue,
                            uncheckedColor = colors.inkBlack,
                            checkmarkColor = colors.pureWhite
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = secondOptionLabel,
                        color = colors.inkBlack,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    SmallWhiteAudioIcon(
                        spokenText = secondOptionLabel,
                        testTag = "boutique_audio_journee_option"
                    )
                }

                if (hasJournee) {
                    Spacer(modifier = Modifier.height(8.dp))
                    RequiredLabel(text = stringResource(R.string.boutique_label_journee_price))
                    Spacer(modifier = Modifier.height(6.dp))
                    PeachTextField(
                        value = journeePrice,
                        onValueChange = onJourneePriceChange,
                        placeholder = stringResource(R.string.boutique_placeholder_journee_price),
                        isError = journeePriceError,
                        errorMessage = stringResource(R.string.boutique_err_journee_price),
                        showCfaSuffix = true,
                        testTag = "boutique_input_journee_price"
                    )
                }
            }
            }
        }
    }
}

