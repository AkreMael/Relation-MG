package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoutiqueCategory
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.ImmobilierTransactionMode
import com.example.data.PartnerWallet
import com.example.data.PartnershipFormConfig
import com.example.data.formatAmountWithCfa
import com.example.ui.components.BackPillButton
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.components.appWhiteOutlinedTextFieldColors
import com.example.ui.theme.LocalRelationColors

@Composable
fun PaiementScreen(
    uiState: FormUiState,
    onBack: () -> Unit,
    onConfirmWavePayment: () -> Unit,
    partnershipState: PartnershipUiState? = null,
    partnershipConfigs: Map<com.example.data.PartnerActivityType, PartnershipFormConfig> = emptyMap(),
    onWaveReferenceChange: (String) -> Unit = {},
    onValidatePartnershipWaveReference: () -> Unit = {},
    onReopenWaveForAmount: (Int) -> Unit = {},
    myWallets: List<PartnerWallet> = emptyList(),
    preferredWalletPartnerId: String? = null,
    isPayingWithWallet: Boolean = false,
    insufficientBalanceDialogSignal: Int = 0,
    onPayWithWallet: (walletPartnerId: String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val scrollState = rememberScrollState()

    val otherZoneTrigger = stringResource(R.string.zone_other_trigger)
    val badgeText: String
    val amountNumberText: String
    val amountInt: Int
    val secureNoteText: String
    val isPublishingActive: Boolean
    val recapRows: List<Pair<String, String>>

    val isPartnershipActivation = uiState.activePaymentFlow == PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION
    val isPartnerPublication = uiState.activePaymentFlow == PaymentFlowType.PARTNER_PUBLICATION
    val hasPendingPartnershipStep2 = when (uiState.activePaymentFlow) {
        PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION -> partnershipState?.pendingSpaceActivationOutcome != null
        PaymentFlowType.PARTNER_PUBLICATION -> partnershipState?.pendingPublicationOutcome != null
        else -> false
    }

    when (uiState.activePaymentFlow) {
        PaymentFlowType.BOUTIQUE_LISTING -> {
            val bForm = uiState.boutiqueForm
            val fee = bForm.totalFeeCfa
            amountInt = fee
            badgeText = stringResource(R.string.boutique_pay_badge)
            amountNumberText = fee.toString()
            secureNoteText = stringResource(R.string.boutique_pay_secure_note, fee)
            isPublishingActive = bForm.isPublishing

            val categoryLabel = when (bForm.activeCategory) {
                BoutiqueCategory.AFFICHES -> stringResource(R.string.boutique_cat_affiches)
                BoutiqueCategory.LOCATION -> stringResource(R.string.boutique_cat_location)
                BoutiqueCategory.VENTE -> stringResource(R.string.boutique_cat_vente)
                BoutiqueCategory.IMMOBILIER -> stringResource(R.string.boutique_cat_immobilier)
                BoutiqueCategory.RESIDENCE -> stringResource(R.string.boutique_cat_residence)
                BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_cat_hotel)
                BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_cat_restaurant)
            }
            val bPhotosCount = bForm.photos.size
            val bPhotosDisplay = if (bPhotosCount > 1) {
                stringResource(R.string.recap_photos_plural, bPhotosCount)
            } else {
                stringResource(R.string.recap_photos_singular, bPhotosCount)
            }

            val rows = mutableListOf<Pair<String, String>>()
            rows += "Type d'annonce" to categoryLabel
            if (bForm.activeCategory == BoutiqueCategory.IMMOBILIER) {
                rows += stringResource(R.string.boutique_label_immo_type) to bForm.propertyType
                val choiceLabel = if (bForm.transactionMode == ImmobilierTransactionMode.A_LOUER) {
                    stringResource(R.string.boutique_choice_louer)
                } else {
                    stringResource(R.string.boutique_choice_vendre)
                }
                rows += stringResource(R.string.boutique_label_immo_choice) to choiceLabel
            }
            val titleKey = when (bForm.activeCategory) {
                BoutiqueCategory.RESIDENCE -> stringResource(R.string.boutique_recap_residence_name)
                BoutiqueCategory.HOTEL -> stringResource(R.string.boutique_label_hotel_name)
                BoutiqueCategory.RESTAURANT -> stringResource(R.string.boutique_label_restaurant_name)
                else -> "Titre"
            }
            rows += titleKey to bForm.title.trim()
            if (bForm.activeCategory == BoutiqueCategory.RESIDENCE || bForm.activeCategory == BoutiqueCategory.HOTEL) {
                if (bForm.hasPassage && bForm.passagePrice.trim().isNotEmpty()) {
                    rows += stringResource(R.string.boutique_label_passage_price) to formatAmountWithCfa(bForm.passagePrice)
                }
                if (bForm.hasJournee && bForm.journeePrice.trim().isNotEmpty()) {
                    val journeeRecapLabel = if (bForm.activeCategory == BoutiqueCategory.RESIDENCE) {
                        "${stringResource(R.string.boutique_checkbox_nue_nuit)} (${stringResource(R.string.boutique_label_journee_price)})"
                    } else {
                        stringResource(R.string.boutique_label_journee_price)
                    }
                    rows += journeeRecapLabel to formatAmountWithCfa(bForm.journeePrice)
                }
            } else if (bForm.activeCategory != BoutiqueCategory.AFFICHES && bForm.priceText.trim().isNotEmpty()) {
                val priceRecapLabel = if (bForm.activeCategory == BoutiqueCategory.RESTAURANT) {
                    stringResource(R.string.boutique_label_restaurant_tarifs)
                } else {
                    stringResource(R.string.boutique_card_price_label)
                }
                rows += priceRecapLabel to formatAmountWithCfa(bForm.priceText)
            }
            if (bForm.activeCategory == BoutiqueCategory.IMMOBILIER ||
                bForm.activeCategory == BoutiqueCategory.RESIDENCE ||
                bForm.activeCategory == BoutiqueCategory.HOTEL
            ) {
                val locLabel = if (bForm.activeCategory == BoutiqueCategory.IMMOBILIER) {
                    stringResource(R.string.boutique_label_immo_location)
                } else {
                    stringResource(R.string.boutique_label_residence_location)
                }
                rows += locLabel to bForm.location.trim()
            }
            if (bForm.activeCategory == BoutiqueCategory.HOTEL && bForm.servicesInfo.trim().isNotEmpty()) {
                rows += stringResource(R.string.boutique_label_hotel_services) to bForm.servicesInfo.trim()
            }
            rows += stringResource(R.string.recap_photos) to bPhotosDisplay
            rows += "WhatsApp" to if (bForm.includeWhatsapp) {
                "Activé (+190 F CFA) · ${uiState.whatsapp.trim()}"
            } else {
                "Non inclus"
            }
            recapRows = rows
        }

        PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION -> {
            val pState = partnershipState ?: PartnershipUiState()
            val isLateSpaceActivation = pState.activatingSpaceForPartnerId != null
            val listingFee = PartnershipFormConfig.DEFAULT_PARTNER_LISTING_FEE_CFA
            val fee = (pState.pendingSpaceActivationOutcome?.amountCfa?.takeIf { it > 0L }
                ?: pState.currentOnboardingFeeCfa(partnershipConfigs))
                .coerceAtLeast(listingFee)
                .toInt()
            val spacePartFee = (fee.toLong() - listingFee).coerceAtLeast(0L)
            amountInt = fee
            badgeText = when {
                isLateSpaceActivation -> stringResource(R.string.partnership_pay_late_space_badge)
                pState.spaceRequested -> stringResource(R.string.partnership_pay_space_badge)
                else -> stringResource(R.string.partnership_pay_listing_badge)
            }
            amountNumberText = fee.toString()
            secureNoteText = when {
                isLateSpaceActivation ->
                    "Vous serez redirigé vers Wave pour régler $fee F CFA afin d'activer Mon Espace Partenaire sur votre partenariat existant."
                pState.spaceRequested ->
                    "Vous serez redirigé vers Wave pour régler $fee F CFA ($listingFee F mise en ligne + $spacePartFee F espace partenaire)."
                else ->
                    "Vous serez redirigé vers Wave pour régler $fee F CFA pour la mise en ligne du partenaire."
            }
            isPublishingActive = pState.isSubmittingApplication
            val company = pState.formFieldValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME]?.trim().orEmpty()
            val manager = pState.formFieldValues[DefaultPartnershipFormSchemas.KEY_MANAGER_NAME]?.trim().orEmpty()
            val city = pState.formFieldValues[DefaultPartnershipFormSchemas.KEY_CITY]?.trim().orEmpty()
            val phone = pState.formFieldValues[DefaultPartnershipFormSchemas.KEY_PHONE]?.trim().orEmpty()
            recapRows = listOf(
                "Type de partenaire" to pState.selectedActivityType.shortLabel,
                "Entreprise / Agence" to company.ifBlank { "-" },
                "Responsable" to manager.ifBlank { "-" },
                "Ville / Zone" to city.ifBlank { "-" },
                "Téléphone" to phone.ifBlank { "-" },
                "Option sélectionnée" to when {
                    isLateSpaceActivation -> "Activation Mon Espace Partenaire ($fee F CFA)"
                    pState.spaceRequested -> "Mise en ligne + Espace partenaire ($fee F CFA)"
                    else -> "Mise en ligne simple ($fee F CFA)"
                }
            )
        }

        PaymentFlowType.PARTNER_PUBLICATION -> {
            val pState = partnershipState ?: PartnershipUiState()
            val fee = (pState.pendingPublicationFeeCfa.takeIf { it > 0L }
                ?: pState.currentPublicationFeeCfa(partnershipConfigs)).toInt()
            amountInt = fee
            badgeText = stringResource(R.string.partnership_pay_pub_badge)
            amountNumberText = fee.toString()
            secureNoteText = "Tarif de publication partenaire : $fee F CFA. La publication ne devient visible aux visiteurs qu'après confirmation effective du paiement."
            isPublishingActive = pState.isProcessingPubAction
            val titleDisplay = pState.pendingPublicationTitle.ifBlank { pState.pubTitle.trim() }
            val categoryDisplay = pState.pendingPublicationCategory.ifBlank { pState.pubCategoryTag.trim() }
            val priceDisplay = pState.pendingPublicationPriceSummary.ifBlank {
                if (pState.pubHasPrice && pState.pubPriceText.isNotBlank()) {
                    formatAmountWithCfa(pState.pubPriceText)
                } else {
                    ""
                }
            }
            val companyDisplay = pState.pendingPublicationCompanyName.ifBlank { "Partenaire RELATION MG" }
            recapRows = buildList {
                add("Partenaire" to companyDisplay)
                if (categoryDisplay.isNotBlank()) add("Catégorie" to categoryDisplay)
                add("Titre de l'offre" to titleDisplay.ifBlank { "-" })
                if (priceDisplay.isNotBlank()) add("Prix affiché" to priceDisplay)
                add("WhatsApp & Appel" to if (pState.pubIncludeWhatsapp) "Activé (+190 F CFA)" else "Non inclus")
                add("Statut actuel" to if (hasPendingPartnershipStep2) "En attente de confirmation Wave" else "Prêt pour paiement Wave")
            }
        }

        PaymentFlowType.PROFESSIONAL_STUDY -> {
            val sForm = uiState.professionalStudyForm
            val fee = sForm.totalFeeCfa
            amountInt = fee
            badgeText = stringResource(R.string.prof_study_pay_badge)
            amountNumberText = fee.toString()
            secureNoteText = stringResource(R.string.prof_study_pay_secure_note_format, fee)
            isPublishingActive = sForm.isPublishing
            recapRows = buildList {
                add("Nom et prénom" to sForm.fullName.trim())
                add("Ville" to sForm.city.trim())
                add("Téléphone / WhatsApp" to sForm.phoneWhatsapp.trim())
                val levelOnly = sForm.resolvedEducationLevelOnly
                val diplomaOnly = sForm.resolvedDiplomaOnly
                if (levelOnly.isNotBlank() || diplomaOnly.isNotBlank()) {
                    if (levelOnly.isNotBlank()) add("Niveau d'études" to levelOnly)
                    if (diplomaOnly.isNotBlank()) add("Série ou diplôme" to diplomaOnly)
                } else {
                    add("Niveau / Diplôme" to sForm.resolvedCombinedEducationLevel)
                }
                add("Domaine d'études" to sForm.resolvedStudyField)
                add("Établissement" to sForm.institution.trim())
                add("Spécialité" to sForm.specialty.trim())
                if (sForm.skills.isNotBlank()) {
                    add("Compétences" to sForm.skills.trim())
                }
                if (sForm.experiences.isNotBlank()) {
                    add("Expériences" to sForm.experiences.trim())
                }
                if (sForm.description.isNotBlank()) {
                    add("Description" to sForm.description.trim())
                }
                add("CV joint" to sForm.cvFileName.ifBlank { "-" })
                add("WhatsApp & Appel" to if (sForm.includeWhatsapp) "Activé (+190 F CFA)" else "Non inclus")
            }
        }

        PaymentFlowType.PUBLICATION_BOOST -> {
            val bForm = uiState.boostForm
            val fee = bForm.priceCfa
            amountInt = fee
            badgeText = stringResource(R.string.boost_pay_badge, bForm.selectedPlatform.displayLabel)
            amountNumberText = fee.toString()
            secureNoteText = stringResource(R.string.boost_pay_secure_note, fee)
            isPublishingActive = bForm.isSubmitting
            val payload = bForm.payload
            val rows = mutableListOf<Pair<String, String>>()
            if (payload != null) {
                rows += "Publication" to payload.title
                if (payload.categoryLabel.isNotBlank()) {
                    rows += "Catégorie" to payload.categoryLabel
                }
            }
            rows += "Plateforme" to bForm.selectedPlatform.displayLabel
            rows += "Durée et tarif" to stringResource(bForm.selectedDuration.labelRes)
            rows += "Contact" to bForm.resolvedPhone(uiState.whatsapp)
            if (bForm.websiteUrl.trim().isNotEmpty()) {
                rows += "Site web" to bForm.websiteUrl.trim()
            }
            rows += "Vidéo jointe" to if (bForm.hasVideoAttached) bForm.videoFileName else "Aucune"
            recapRows = rows
        }

        PaymentFlowType.WORKER_PROFILE -> {
            val zoneDisplay = if (uiState.zone == otherZoneTrigger) {
                stringResource(R.string.recap_zone_autre_prefix, uiState.zoneAutre.trim())
            } else {
                uiState.zone
            }
            val photosCount = uiState.photos.size
            val photosDisplay = if (photosCount > 1) {
                stringResource(R.string.recap_photos_plural, photosCount)
            } else {
                stringResource(R.string.recap_photos_singular, photosCount)
            }
            val fee = uiState.workerFeeCfa
            amountInt = fee
            badgeText = stringResource(R.string.pay_badge)
            amountNumberText = fee.toString()
            secureNoteText = "Vous serez redirigé vers Wave pour régler $fee F CFA afin de publier votre offre."
            isPublishingActive = uiState.isPublishing
            recapRows = buildList {
                add(stringResource(R.string.recap_nom) to uiState.activeWorkerNom.trim())
                add(stringResource(R.string.recap_ville) to uiState.activeWorkerVille.trim())
                add(stringResource(R.string.recap_whatsapp) to uiState.activeWorkerWhatsapp.trim())
                add(stringResource(R.string.recap_domaine) to uiState.domaine)
                add(stringResource(R.string.recap_metier) to uiState.metier.trim())
                if (uiState.experience.isNotBlank()) {
                    add(stringResource(R.string.recap_experience) to uiState.experience)
                }
                add(stringResource(R.string.recap_dispo) to uiState.dispo)
                add(stringResource(R.string.recap_zone) to zoneDisplay)
                add(stringResource(R.string.recap_photos) to photosDisplay)
                val whatsappRecapValue = if (uiState.includeWhatsapp) {
                    val chosenPhone = uiState.resolvedWorkerWhatsappAndCallPhone
                    if (uiState.workerListingTarget == WorkerListingTarget.RELATIVE && chosenPhone.isNotBlank()) {
                        "Activé (+190 F CFA) · $chosenPhone"
                    } else {
                        "Activé (+190 F CFA)"
                    }
                } else {
                    "Non inclus"
                }
                add("WhatsApp & Appel" to whatsappRecapValue)
            }
        }
    }

    val walletIdsKey = myWallets.joinToString(",") { it.partnerId }
    var selectedWalletPartnerId by rememberSaveable(preferredWalletPartnerId, walletIdsKey) {
        mutableStateOf(
            preferredWalletPartnerId?.takeIf { id -> myWallets.any { it.partnerId == id } }
                ?: myWallets.maxByOrNull { it.balanceCfa }?.partnerId
                ?: myWallets.firstOrNull()?.partnerId.orEmpty()
        )
    }
    val activeWallet = myWallets.firstOrNull { it.partnerId == selectedWalletPartnerId }
        ?: myWallets.firstOrNull()
    var showInsufficientBalanceDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(insufficientBalanceDialogSignal) {
        if (insufficientBalanceDialogSignal > 0) {
            showInsufficientBalanceDialog = true
        }
    }

    val onWalletOptionClick: () -> Unit = {
        val requiredCfa = amountInt.toLong()
        if (activeWallet == null || activeWallet.balanceCfa < requiredCfa) {
            showInsufficientBalanceDialog = true
        } else {
            onPayWithWallet(activeWallet.partnerId)
        }
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.36f,
        bottomBackdropOverlayBottomAlpha = 0.14f,
        bottomBackdropHeightFraction = 0.45f,
        bottomBackdropTag = "payment_orange_bottom_backdrop",
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp)
                .padding(top = 22.dp, bottom = 60.dp)
        ) {
            BackPillButton(onClick = onBack)

            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.pureWhite,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 26.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pay_title),
                        color = colors.greenPrimary,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.pay_subtitle),
                        color = colors.cardSubtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 24.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.amountBoxBlack, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 18.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                letterSpacing = 0.5.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = amountNumberText,
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 52.sp,
                                lineHeight = 56.sp
                            ),
                            modifier = Modifier.testTag("payment_amount_number")
                        )
                        Text(
                            text = stringResource(R.string.pay_amount_currency),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    HorizontalDivider(thickness = 1.dp, color = colors.recapDivider)
                    recapRows.forEach { (label, value) ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 11.dp)
                        ) {
                            Text(
                                text = label,
                                color = colors.recapLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                modifier = Modifier.weight(0.44f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = value,
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                ),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.56f)
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = colors.recapDivider)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if ((isPartnershipActivation || isPartnerPublication) && hasPendingPartnershipStep2) {
                        // Step 2: Explicit Wave reference confirmation before activating/publishing!
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.brandOrange.copy(alpha = 0.1f),
                            border = BorderStroke(1.5.dp, colors.brandOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partnership_wave_confirmation_card")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = colors.brandOrange,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isPartnerPublication) {
                                            "Publication en attente de paiement ($amountInt F CFA)"
                                        } else {
                                            "Activation en attente de paiement ($amountInt F CFA)"
                                        },
                                        color = colors.inkBlack,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }

                                Text(
                                    text = if (isPartnerPublication) {
                                        "Votre publication n'est pas encore visible aux visiteurs. Après votre règlement sur Wave, saisissez la référence de transaction pour la publier."
                                    } else {
                                        "Votre demande est enregistrée. Saisissez la référence de votre transaction Wave après règlement."
                                    },
                                    color = colors.cardSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp)
                                )

                                OutlinedTextField(
                                    value = partnershipState?.waveReferenceInput.orEmpty(),
                                    onValueChange = onWaveReferenceChange,
                                    label = { Text(stringResource(R.string.partnership_wave_ref_label)) },
                                    placeholder = { Text(stringResource(R.string.partnership_wave_ref_placeholder)) },
                                    trailingIcon = {
                                        SmallWhiteAudioIcon(
                                            spokenText = stringResource(R.string.partnership_wave_ref_label),
                                            testTag = "partnership_wave_ref_audio_icon"
                                        )
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(color = colors.inkBlack, fontSize = 15.sp),
                                    colors = appWhiteOutlinedTextFieldColors(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("partnership_wave_reference_input")
                                )

                                val isConfirming = partnershipState?.isConfirmingWavePayment == true
                                Button(
                                    onClick = onValidatePartnershipWaveReference,
                                    enabled = !isConfirming,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.greenPrimary,
                                        contentColor = colors.pureWhite
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("partnership_confirm_wave_reference_button")
                                ) {
                                    if (isConfirming) {
                                        CircularProgressIndicator(
                                            color = colors.pureWhite,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = stringResource(R.string.partnership_wave_confirm_cta),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onReopenWaveForAmount(amountInt) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("partnership_reopen_wave_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.partnership_wave_reopen_cta),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = onWalletOptionClick,
                                    enabled = !isConfirming && !isPayingWithWallet && !isPublishingActive,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.5.dp, colors.brandOrange),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("pay_with_wallet_button")
                                ) {
                                    if (isPayingWithWallet) {
                                        CircularProgressIndicator(
                                            color = colors.brandOrange,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.pay_wallet_processing),
                                            color = colors.brandOrange,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = colors.brandOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.pay_wallet_cta),
                                            color = colors.brandOrange,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (myWallets.size > 1) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                items(myWallets, key = { it.partnerId }) { wallet ->
                                    val isSelected = wallet.partnerId == activeWallet?.partnerId
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedWalletPartnerId = wallet.partnerId },
                                        label = {
                                            Text(
                                                text = "${wallet.companyName} (${wallet.balanceCfa} F)",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.brandOrange.copy(alpha = 0.16f),
                                            selectedLabelColor = colors.inkBlack
                                        )
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.brandOrange.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, colors.brandOrange.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = colors.brandOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (activeWallet != null) {
                                        stringResource(
                                            R.string.pay_wallet_balance_hint_format,
                                            activeWallet.companyName,
                                            activeWallet.balanceCfa.toInt()
                                        )
                                    } else {
                                        stringResource(R.string.pay_wallet_no_balance_hint)
                                    },
                                    color = colors.inkBlack,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    ),
                                    modifier = Modifier.testTag("payment_wallet_balance_hint")
                                )
                            }
                        }

                        Button(
                            onClick = onWalletOptionClick,
                            enabled = !isPublishingActive && !isPayingWithWallet,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandOrange,
                                contentColor = colors.pureWhite
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 4.dp,
                                pressedElevation = 2.dp
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("pay_with_wallet_button")
                        ) {
                            if (isPayingWithWallet || isPublishingActive) {
                                CircularProgressIndicator(
                                    color = colors.pureWhite,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.pay_wallet_processing),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp
                                    )
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.pay_wallet_cta),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = onConfirmWavePayment,
                            enabled = !isPublishingActive && !isPayingWithWallet,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.greenPrimary,
                                contentColor = colors.pureWhite
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 5.dp,
                                pressedElevation = 2.dp
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("confirm_payment_button")
                        ) {
                            if (isPublishingActive && !isPayingWithWallet) {
                                CircularProgressIndicator(
                                    color = colors.pureWhite,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.apercu_publishing),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.5.sp
                                    )
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_wave_payment),
                                    contentDescription = stringResource(R.string.cd_wave_logo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, colors.pureWhite, CircleShape)
                                        .testTag("payment_wave_logo")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.pay_confirm_cta),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = secureNoteText,
                        color = colors.secureNote,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showInsufficientBalanceDialog) {
        AlertDialog(
            onDismissRequest = { showInsufficientBalanceDialog = false },
            containerColor = colors.pureWhite,
            titleContentColor = colors.inkBlack,
            textContentColor = colors.inkBlack,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = colors.brandOrange
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.pay_wallet_insufficient_title),
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.pay_wallet_insufficient_message),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    modifier = Modifier.testTag("wallet_insufficient_message")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInsufficientBalanceDialog = false
                        onConfirmWavePayment()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("wallet_insufficient_pay_direct_button")
                ) {
                    Text(
                        text = stringResource(R.string.pay_direct_cta),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showInsufficientBalanceDialog = false },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("wallet_insufficient_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.pay_wallet_cancel_cta),
                        color = colors.inkBlack,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            modifier = Modifier.testTag("wallet_insufficient_dialog")
        )
    }
}
