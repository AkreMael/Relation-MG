package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.PartnerActivityType
import com.example.data.PartnerPrivateProfile
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnerWallet
import com.example.data.PartnerWalletSourceType
import com.example.data.PartnerWalletTransaction
import com.example.data.PartnerWalletTransactionType
import com.example.data.PartnershipFormConfig
import com.example.data.PartnershipPayment
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipPaymentType
import com.example.data.PartnershipRequest
import com.example.data.PartnershipRequestStatus
import com.example.data.PendingPublicationOutcome
import com.example.ui.theme.RelationMgTheme
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class PartnershipModuleUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeScreen_alternatingBanner_swipesBidirectionallyAndOpensPartnersDirectory() {
        var openedPartners = false
        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = FormUiState(nom = "Maël", ville = "Abidjan", whatsapp = "0506616396"),
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
                    onNavigateToPartnersDirectory = { openedPartners = true },
                    onOpenProfile = {},
                    onNomChange = {},
                    onVilleChange = {},
                    onWhatsappChange = {},
                    onDomaineSelect = {},
                    onMetierChange = {},
                    onExperienceSelect = {},
                    onDispoSelect = {},
                    onZoneSelect = { _, _ -> },
                    onZoneAutreChange = {},
                    onPresentationChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onOpportuniteChange = {},
                    onSubmitClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("alternating_promo_partnership_carousel").performScrollTo()
        composeTestRule.onNodeWithTag("banner_offer_promo").assertIsDisplayed()

        // Swipe left to show Partnership banner
        composeTestRule.onNodeWithTag("alternating_promo_partnership_carousel")
            .performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("banner_partnership_offers").assertIsDisplayed()
        composeTestRule.onNodeWithText("DÉCOUVRIR LES OFFRES DE PARTENARIAT", substring = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("banner_partnership_offers").performClick()
        composeTestRule.waitForIdle()
        assertTrue(openedPartners)

        // Swipe right back to offer_promo
        composeTestRule.onNodeWithTag("alternating_promo_partnership_carousel")
            .performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("banner_offer_promo").assertIsDisplayed()
    }

    @Test
    fun profileDrawer_gatesAdminAndSpaceButtonsProperly() {
        var isAdmin by mutableStateOf(false)
        var hasSpace by mutableStateOf(false)

        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Maël Akre", ville = "Bassam", whatsapp = "0506616396"),
                    userEmail = "user@gmail.com",
                    isAdmin = isAdmin,
                    hasPartnerSpaceAccess = hasSpace,
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    onOpenSignPartnership = {},
                    onOpenPartnerSpace = {},
                    onOpenAdminPartnerships = {},
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_sign_partnership_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_my_partner_space_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("profile_admin_partnerships_button").assertDoesNotExist()

        isAdmin = true
        hasSpace = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_my_partner_space_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_admin_partnerships_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun partnershipWelcomeScreen_displaysRequiredTitleAndActivityChoices() {
        var selectedType by mutableStateOf(PartnerActivityType.ENTREPRISE)
        var nextClicked = false

        composeTestRule.setContent {
            RelationMgTheme {
                PartnershipWelcomeScreen(
                    selectedActivityType = selectedType,
                    myRequests = emptyList(),
                    mySpaces = emptyList(),
                    onSelectActivityType = { selectedType = it },
                    onNextClick = { nextClicked = true },
                    onOpenMyPartnerSpace = {},
                    onOpenPartnersDirectory = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_welcome_title")
            .assertTextContains("BIENVENUE DANS L'OPTION DE PARTENARIAT")

        PartnerActivityType.entries.forEach { type ->
            composeTestRule.onNodeWithTag("partnership_type_option_${type.firestoreValue}")
                .performScrollTo()
                .assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("partnership_type_option_AGENCE_IMMOBILIERE").performClick()
        composeTestRule.waitForIdle()
        assertEquals(PartnerActivityType.AGENCE_IMMOBILIERE, selectedType)

        composeTestRule.onNodeWithTag("partnership_welcome_next_button").performScrollTo().performClick()
        assertTrue(nextClicked)
    }

    @Test
    fun partnershipFormScreen_activateSpaceCheckboxUpdatesFeeAndCta() {
        var state by mutableStateOf(
            PartnershipUiState(selectedActivityType = PartnerActivityType.AGENCE_AUTOMOBILE)
        )
        val config = DefaultPartnershipFormSchemas.defaultConfigFor(PartnerActivityType.AGENCE_AUTOMOBILE)

        composeTestRule.setContent {
            RelationMgTheme {
                PartnershipFormScreen(
                    uiState = state,
                    formConfig = config,
                    onBack = {},
                    onFieldChange = { key, value ->
                        state = state.copy(formFieldValues = state.formFieldValues + (key to value))
                    },
                    onAllowPublicGmailChange = { state = state.copy(allowPublicGmail = it) },
                    onPickLogoClick = {},
                    onClearLogoClick = {},
                    onSpaceRequestedChange = { state = state.copy(spaceRequested = it) },
                    onSubmitClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_total_fee_value")
            .performScrollTo()
            .assertTextContains("290 F CFA")
        composeTestRule.onNodeWithTag("partnership_form_submit_button")
            .performScrollTo()
            .assertTextContains("Continuer vers le paiement (290 F CFA)")

        composeTestRule.onNodeWithTag("partnership_activate_space_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_total_fee_value")
            .performScrollTo()
            .assertTextContains("1290 F CFA")
        composeTestRule.onNodeWithTag("partnership_form_submit_button")
            .performScrollTo()
            .assertTextContains("Continuer vers le paiement (1290 F CFA)")
    }

    @Test
    fun profileDrawer_showsWalletAboveVilleForPartnersAndWalletMenuButton() {
        var isPartner by mutableStateOf(false)
        var walletClicks = 0
        val wallets = listOf(
            PartnerWallet(
                id = "p1",
                partnerId = "p1",
                ownerUid = "u1",
                companyName = "Prestige Auto",
                balanceCfa = 300L,
                totalEarnedCfa = 300L,
                creditedPublicationsCount = 2L
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Maël Akre", ville = "Abidjan", whatsapp = "0506616396"),
                    userEmail = "user@gmail.com",
                    isPartnerUser = isPartner,
                    partnerWallets = if (isPartner) wallets else emptyList(),
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    onOpenPartnerWallet = { walletClicks++ },
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_wallet_info_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("profile_wallet_button").assertDoesNotExist()

        isPartner = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_wallet_button").assertDoesNotExist()
        val walletBounds = composeTestRule.onNodeWithTag("profile_wallet_info_row")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("300 F CFA", substring = true)
            .getBoundsInRoot()
        val villeBounds = composeTestRule.onNodeWithText("Ville")
            .performScrollTo()
            .assertIsDisplayed()
            .getBoundsInRoot()
        assertTrue(
            "Le portefeuille partenaire doit apparaître juste au-dessus de Ville",
            walletBounds.bottom <= villeBounds.top + androidx.compose.ui.unit.Dp(24f) &&
                walletBounds.top < villeBounds.top
        )

        composeTestRule.onNodeWithTag("profile_wallet_info_row").performScrollTo().performClick()
        assertEquals(1, walletClicks)
    }

    @Test
    fun partnerWalletScreen_isolatesPerPartnerWalletsAndShows150Transactions() {
        val w1 = PartnerWallet(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Agence Soleil",
            balanceCfa = 300L,
            totalEarnedCfa = 300L,
            creditedPublicationsCount = 2L
        )
        val w2 = PartnerWallet(
            id = "p2",
            partnerId = "p2",
            ownerUid = "u1",
            companyName = "Auto Express",
            balanceCfa = 150L,
            totalEarnedCfa = 150L,
            creditedPublicationsCount = 1L
        )
        val txs = listOf(
            PartnerWalletTransaction(
                id = "tx1",
                partnerId = "p1",
                partnerOwnerUid = "u1",
                amountCfa = 150L,
                sourceType = PartnerWalletSourceType.PROVIDER,
                sourcePublicationId = "prov1",
                sourceTitle = "Électricien bâtiment"
            ),
            PartnerWalletTransaction(
                id = "tx2",
                partnerId = "p1",
                partnerOwnerUid = "u1",
                amountCfa = 150L,
                sourceType = PartnerWalletSourceType.BOUTIQUE,
                sourcePublicationId = "bout1",
                sourceTitle = "Villa Riviera"
            ),
            PartnerWalletTransaction(
                id = "tx3",
                partnerId = "p2",
                partnerOwnerUid = "u1",
                amountCfa = 150L,
                sourceType = PartnerWalletSourceType.PARTNER_PUBLICATION,
                sourcePublicationId = "pub1",
                sourceTitle = "Location SUV"
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerWalletScreen(
                    wallets = listOf(w1, w2),
                    transactions = txs,
                    myRequests = emptyList(),
                    myPublicProfiles = emptyList(),
                    onBack = {},
                    onBecomePartnerClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_wallet_balance_value").assertTextContains("300 F CFA")
        composeTestRule.onNodeWithTag("partner_wallet_tx_tx1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_wallet_tx_tx2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_wallet_tx_tx3").assertDoesNotExist()

        composeTestRule.onNodeWithTag("partner_wallet_chip_p2").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_wallet_balance_value").assertTextContains("150 F CFA")
        composeTestRule.onNodeWithTag("partner_wallet_tx_tx3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_wallet_tx_tx1").assertDoesNotExist()
    }

    @Test
    fun paiementScreen_partnershipOnboarding_displays290SimpleAnd1290WithSpace() {
        var spaceRequested by mutableStateOf(false)

        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = FormUiState(activePaymentFlow = PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION),
                    onBack = {},
                    onConfirmWavePayment = {},
                    partnershipState = PartnershipUiState(
                        selectedActivityType = PartnerActivityType.ENTREPRISE,
                        spaceRequested = spaceRequested,
                        isValidatedForSpacePayment = true
                    ),
                    partnershipConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs()
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("290")

        spaceRequested = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("1290")
        composeTestRule.onNodeWithText("290 F mise en ligne + 1000 F espace partenaire", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun partnerDetailScreen_showsGmailButtonOnlyWhenAuthorized() {
        var partner by mutableStateOf(
            PartnerPublicProfile(
                partnerId = "p1",
                ownerUid = "u1",
                activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                companyName = "Prestige Auto CI",
                city = "Abidjan",
                publicDescription = "Vente et location premium",
                offeredServices = "Location",
                publicPhone = "0506616396",
                publicGmail = "",
                allowPublicGmail = false,
                publicActive = true,
                spaceEnabled = true
            )
        )
        var gmailClickedWith: String? = null

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerDetailScreen(
                    partner = partner,
                    publicationsState = StreamUiState.Success(emptyList()),
                    onSelectPartnerForStream = {},
                    onBack = {},
                    onCallPhone = {},
                    onWhatsappPhone = {},
                    onOpenGmailEmail = { mail, _ -> gmailClickedWith = mail },
                    onOpenWebsiteUrl = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Partner info block starts collapsed by default
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_expanded_content").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_detail_call_button").assertDoesNotExist()

        // Expand partner details
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_header").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_detail_expanded_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_call_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_whatsapp_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_gmail_button").assertDoesNotExist()

        partner = partner.copy(
            allowPublicGmail = true,
            publicGmail = "prestige.auto@gmail.com"
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_detail_gmail_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals("prestige.auto@gmail.com", gmailClickedWith)
    }

    @Test
    fun partnerDetailScreen_infoSectionIsCollapsedByDefault_andTogglesOnHeaderClick() {
        val partner = PartnerPublicProfile(
            partnerId = "p_collapse",
            ownerUid = "u1",
            activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
            companyName = "Horizon Immo",
            city = "Abidjan",
            publicDescription = "Agence spécialisée dans les résidences modernes.",
            offeredServices = "Gestion locative et vente",
            offeredProducts = "Villas et appartements",
            publicExtraFields = mapOf("Horaires" to "Lun-Sam 8h-18h"),
            otherContacts = "0102030405",
            publicPhone = "0506616396",
            publicGmail = "contact@horizon.ci",
            allowPublicGmail = true,
            website = "https://horizon-immo.ci",
            publicActive = true,
            spaceEnabled = true
        )
        val publication = PartnerPublication(
            id = "pub_horizon_1",
            partnerId = "p_collapse",
            ownerUid = "u1",
            companyName = "Horizon Immo",
            title = "Villa Cocody Angré",
            description = "4 pièces avec jardin",
            hasPrice = true,
            priceText = "65000000"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerDetailScreen(
                    partner = partner,
                    publicationsState = StreamUiState.Success(listOf(publication)),
                    onSelectPartnerForStream = {},
                    onBack = {},
                    onCallPhone = {},
                    onWhatsappPhone = {},
                    onOpenGmailEmail = { _, _ -> },
                    onOpenWebsiteUrl = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default collapsed state: header, arrow, and publications are visible; details are hidden
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_company_name", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_arrow", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_partner_publication_pub_horizon_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_expanded_content").assertDoesNotExist()
        composeTestRule.onNodeWithText("Agence spécialisée dans les résidences modernes.").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_detail_call_button").assertDoesNotExist()

        // First click expands all partner info and action buttons
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_header").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_detail_expanded_content").assertIsDisplayed()
        composeTestRule.onNodeWithText("Agence spécialisée dans les résidences modernes.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Gestion locative et vente").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Villas et appartements").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Lun-Sam 8h-18h").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Autres contacts : 0102030405").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_call_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_whatsapp_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_gmail_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_detail_website_button").performScrollTo().assertIsDisplayed()

        // Second click collapses the info section again
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_header")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_detail_expanded_content").assertDoesNotExist()
        composeTestRule.onNodeWithText("Agence spécialisée dans les résidences modernes.").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_detail_call_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_partner_publication_pub_horizon_1").assertIsDisplayed()
    }

    @Test
    fun partnerSpaceScreen_sansPrixToggleHidesPriceInput() {
        var state by mutableStateOf(PartnershipUiState())
        val partner = PartnerPublicProfile(
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Immo Soleil",
            city = "Abidjan",
            publicPhone = "0506616396",
            activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
            spaceEnabled = true,
            publicActive = true
        )
        val space = PartnerSpace(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Immo Soleil",
            spaceEnabled = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerSpaceScreen(
                    partner = partner,
                    partnerSpace = space,
                    uiState = state,
                    myPublications = emptyList(),
                    myPayments = emptyList(),
                    onBack = {},
                    onCategoryChange = { state = state.copy(pubCategoryTag = it) },
                    onTitleChange = { state = state.copy(pubTitle = it) },
                    onDescriptionChange = { state = state.copy(pubDescription = it) },
                    onHasPriceChange = { state = state.copy(pubHasPrice = it) },
                    onPriceChange = { state = state.copy(pubPriceText = it) },
                    onCityChange = { state = state.copy(pubCity = it) },
                    onPhoneChange = { state = state.copy(pubContactPhone = it) },
                    onExtraDetailChange = { _, _ -> },
                    onPickPhotosClick = {},
                    onRemoveNewPhoto = {},
                    onRemoveExistingPhoto = {},
                    onSubmitOrEditClick = { _, _ -> },
                    onCancelEditClick = {},
                    onEditPublication = {},
                    onDeletePublication = {},
                    onResumePendingPayment = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_space_price_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_space_publish_button")
            .performScrollTo()
            .assertTextContains("Publier (150 F CFA)")

        composeTestRule.onNodeWithTag("partner_space_no_price_checkbox").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_space_price_input").assertDoesNotExist()
    }

    @Test
    fun paiementScreen_partnerPublication_displays150AndStep2WaveReferenceConfirmation() {
        var pState by mutableStateOf(
            PartnershipUiState(
                pubTitle = "Villa Duplex 4 pièces",
                pubCategoryTag = "Maison à vendre",
                pubHasPrice = true,
                pubPriceText = "45 000 000 F CFA",
                isValidatedForPubPayment = true
            )
        )
        var confirmedRefCalled = false

        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = FormUiState(activePaymentFlow = PaymentFlowType.PARTNER_PUBLICATION),
                    onBack = {},
                    onConfirmWavePayment = {
                        pState = pState.copy(
                            pendingPublicationOutcome = PendingPublicationOutcome(
                                publicationId = "pub1",
                                paymentId = "pay1"
                            )
                        )
                    },
                    partnershipState = pState,
                    partnershipConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs(),
                    onWaveReferenceChange = { pState = pState.copy(waveReferenceInput = it) },
                    onValidatePartnershipWaveReference = { confirmedRefCalled = true },
                    onReopenWaveForAmount = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("150")
        composeTestRule.onNodeWithTag("partnership_wave_confirmation_card").assertDoesNotExist()

        composeTestRule.onNodeWithTag("confirm_payment_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_wave_confirmation_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partnership_wave_reference_input").performTextInput("WV987654")
        composeTestRule.onNodeWithTag("partnership_confirm_wave_reference_button").performScrollTo().performClick()
        assertTrue(confirmedRefCalled)
    }

    @Test
    fun adminPartnershipsScreen_deniesUnauthorizedAndRendersAllAdminTabsWhenAuthorized() {
        var isAdmin by mutableStateOf(false)
        val req = PartnershipRequest(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Entreprise Horizon",
            managerName = "Koffi Jean",
            city = "Abidjan",
            phone = "0700000001",
            spaceRequested = true,
            activationFeeCfa = 1000L,
            status = PartnershipRequestStatus.EN_ATTENTE.firestoreValue
        )
        val priv = PartnerPrivateProfile(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Entreprise Horizon",
            managerName = "Koffi Jean",
            address = "Cocody Angré Lot 42",
            gmail = "horizon@gmail.com",
            allowPublicGmail = false
        )
        val pub = PartnerPublicProfile(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Entreprise Horizon",
            city = "Abidjan",
            publicPhone = "0700000001",
            publicActive = true,
            spaceEnabled = true
        )
        val publication = PartnerPublication(
            id = "pub1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Entreprise Horizon",
            title = "Pack Réseau Pro",
            description = "Installation complète",
            hasPrice = false,
            visibility = "public"
        )
        val payment = PartnershipPayment(
            id = "pay1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Entreprise Horizon",
            type = PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
            amountCfa = 150L,
            status = PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
            waveReference = "WV5511"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                AdminPartnershipsScreen(
                    isAdmin = isAdmin,
                    requests = listOf(req),
                    privateProfiles = listOf(priv),
                    publicProfiles = listOf(pub),
                    spaces = listOf(PartnerSpace(id = "p1", partnerId = "p1", spaceEnabled = true)),
                    publications = listOf(publication),
                    payments = listOf(payment),
                    formConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs(),
                    onBack = {},
                    onDecideRequest = { _, _, _, _ -> },
                    onSetPartnerStatus = { _, _, _ -> },
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, _, _ -> },
                    onSaveFormConfig = { _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_access_denied_card").assertIsDisplayed()

        isAdmin = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_access_denied_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("admin_request_card_p1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Adresse : Cocody Angré Lot 42").assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_tab_partners").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_partner_card_p1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_tab_publications").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_pub_card_pub1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_tab_payments").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_payment_card_pay1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_tab_forms").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_add_form_field_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun paiementScreen_walletOptions_sufficientCreditsPublishWithoutDialog_andInsufficientShowsPrompt() {
        var walletBalance by mutableStateOf(300L)
        var paidWalletPartnerId: String? = null
        var directPayCount = 0

        val uiState = FormUiState(
            nom = "Konan Serge",
            ville = "Abidjan",
            whatsapp = "0701020304",
            domaine = "Informatique",
            metier = "Développeur Android",
            presentation = "5 ans d'expérience mobile",
            opportunite = "Missions freelance",
            photos = listOf(SelectedPhoto(android.net.Uri.parse("file:///tmp/p.jpg"), "p.jpg", 1024L)),
            isValidatedForPayment = true,
            activePaymentFlow = PaymentFlowType.WORKER_PROFILE
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = uiState,
                    onBack = {},
                    onConfirmWavePayment = { directPayCount++ },
                    myWallets = listOf(
                        PartnerWallet(
                            id = "partner_w1",
                            partnerId = "partner_w1",
                            ownerUid = "u1",
                            companyName = "Prestige CI",
                            balanceCfa = walletBalance,
                            totalEarnedCfa = 300L,
                            creditedPublicationsCount = 2L
                        )
                    ),
                    preferredWalletPartnerId = "partner_w1",
                    onPayWithWallet = { partnerId -> paidWalletPartnerId = partnerId }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Both options visible
        composeTestRule.onNodeWithTag("pay_with_wallet_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("PAYER AVEC MON PORTEFEUILLE")
        composeTestRule.onNodeWithTag("confirm_payment_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("PAYER DIRECTEMENT")

        // 2. Sufficient balance (300 >= 290): invokes onPayWithWallet immediately without dialog
        composeTestRule.onNodeWithTag("pay_with_wallet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("partner_w1", paidWalletPartnerId)
        composeTestRule.onNodeWithTag("wallet_insufficient_dialog").assertDoesNotExist()

        // 3. Insufficient balance (150 < 290): never debits wallet, shows exact dialog
        paidWalletPartnerId = null
        walletBalance = 150L
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pay_with_wallet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(null, paidWalletPartnerId)
        composeTestRule.onNodeWithTag("wallet_insufficient_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "SOLDE INSUFFISANT ! Souhaitez-vous effectuer un paiement direct pour valider votre publication ?"
        ).assertIsDisplayed()

        // Clicking ANNULER returns to payment screen without direct payment or wallet debit
        composeTestRule.onNodeWithTag("wallet_insufficient_cancel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wallet_insufficient_dialog").assertDoesNotExist()
        assertEquals(0, directPayCount)
        assertEquals(null, paidWalletPartnerId)

        // Trigger insufficient again and click PAYER DIRECTEMENT -> redirects to direct Wave payment
        composeTestRule.onNodeWithTag("pay_with_wallet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wallet_insufficient_pay_direct_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, directPayCount)
        assertEquals(null, paidWalletPartnerId)
    }

    @Test
    fun partnerWalletScreen_rendersBothCreditAndDebitHistoryRows() {
        composeTestRule.setContent {
            RelationMgTheme {
                PartnerWalletScreen(
                    wallets = listOf(
                        PartnerWallet(
                            id = "p1",
                            partnerId = "p1",
                            ownerUid = "u1",
                            companyName = "Ivoire Tech",
                            balanceCfa = 150L,
                            totalEarnedCfa = 300L,
                            creditedPublicationsCount = 2L
                        )
                    ),
                    transactions = listOf(
                        PartnerWalletTransaction(
                            id = "tx_credit",
                            partnerId = "p1",
                            partnerOwnerUid = "u1",
                            transactionType = PartnerWalletTransactionType.CREDIT,
                            amountCfa = 150L,
                            sourceType = PartnerWalletSourceType.BOUTIQUE,
                            sourcePublicationId = "b1",
                            sourceTitle = "Villa Riviera",
                            creditedByUid = "admin"
                        ),
                        PartnerWalletTransaction(
                            id = "tx_debit",
                            partnerId = "p1",
                            partnerOwnerUid = "u1",
                            transactionType = PartnerWalletTransactionType.DEBIT,
                            amountCfa = 150L,
                            sourceType = PartnerWalletSourceType.PARTNER_PUBLICATION,
                            sourcePublicationId = "pub1",
                            sourceTitle = "Promo Fibre",
                            creditedByUid = "u1"
                        )
                    ),
                    myRequests = emptyList(),
                    myPublicProfiles = emptyList(),
                    onBack = {},
                    onBecomePartnerClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_wallet_tx_tx_credit").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("+150 F").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_wallet_tx_tx_debit").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("-150 F").assertIsDisplayed()
    }

    @Test
    fun partnershipWelcomeScreen_blocksAfterTwoPartnerships_andShowsActivateSpaceOnlyWithoutSpace() {
        var isLimitReached by mutableStateOf(false)
        var activatedPartnerId: String? = null

        val reqSimpleAccepted = PartnershipRequest(
            id = "p_simple_acc",
            partnerId = "p_simple_acc",
            ownerUid = "u1",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Entreprise Alpha",
            city = "Abidjan",
            spaceRequested = false,
            status = PartnershipRequestStatus.ACCEPTEE.firestoreValue
        )
        val reqWithSpaceEnabled = PartnershipRequest(
            id = "p_space_on",
            partnerId = "p_space_on",
            ownerUid = "u1",
            activityType = PartnerActivityType.AGENCE_AUTOMOBILE.firestoreValue,
            companyName = "Auto Beta",
            city = "Bouaké",
            spaceRequested = true,
            status = PartnershipRequestStatus.ACCEPTEE.firestoreValue
        )
        val reqRefused = PartnershipRequest(
            id = "p_refused",
            partnerId = "p_refused",
            ownerUid = "u1",
            activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
            companyName = "Résidence Gamma",
            city = "Bassam",
            spaceRequested = false,
            status = PartnershipRequestStatus.REFUSEE.firestoreValue
        )
        val spaces = listOf(
            PartnerSpace(
                id = "p_space_on",
                partnerId = "p_space_on",
                ownerUid = "u1",
                spaceEnabled = true,
                activationPaymentStatus = PartnershipPaymentStatus.CONFIRME.firestoreValue
            ),
            PartnerSpace(
                id = "p_simple_acc",
                partnerId = "p_simple_acc",
                ownerUid = "u1",
                spaceEnabled = false,
                activationPaymentStatus = PartnershipPaymentStatus.CONFIRME.firestoreValue
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnershipWelcomeScreen(
                    selectedActivityType = PartnerActivityType.ENTREPRISE,
                    myRequests = listOf(reqSimpleAccepted, reqWithSpaceEnabled, reqRefused),
                    mySpaces = spaces,
                    onSelectActivityType = {},
                    onNextClick = {},
                    onOpenMyPartnerSpace = {},
                    onOpenPartnersDirectory = {},
                    onBack = {},
                    createdPartnershipsCount = if (isLimitReached) 2 else 1,
                    isCreationLimitReached = isLimitReached,
                    onActivatePartnerSpace = { req, _, _, _ ->
                        activatedPartnerId = req.partnerId
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Below limit (< 2): creation selector & next button remain accessible
        composeTestRule.onNodeWithTag("partnership_welcome_next_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partnership_limit_reached_card").assertDoesNotExist()

        // Once limit of 2 is reached: block creation form & show exact limit message + VOIR MES PARTENARIATS
        isLimitReached = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_welcome_next_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partnership_limit_reached_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partnership_limit_reached_message")
            .assertTextContains("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
        composeTestRule.onNodeWithTag("partnership_limit_view_mine_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("VOIR MES PARTENARIATS")
            .performClick()
        composeTestRule.waitForIdle()

        // ACTIVER MON ESPACE appears ONLY on accepted/pending partnership without spaceEnabled/spaceRequested
        composeTestRule.onNodeWithTag("partnership_activate_space_p_space_on").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partnership_activate_space_p_refused").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partnership_activate_space_p_simple_acc")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("ACTIVER MON ESPACE")
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("p_simple_acc", activatedPartnerId)
    }

    @Test
    fun partnershipFormScreen_blocksNewCreationAtLimit_butAllowsLateSpaceActivationAt1000Cfa() {
        var activatingPartnerId by mutableStateOf<String?>(null)
        var spaceChecked by mutableStateOf(false)
        var viewMineClicks = 0
        val config = DefaultPartnershipFormSchemas.defaultConfigFor(PartnerActivityType.ENTREPRISE)

        composeTestRule.setContent {
            RelationMgTheme {
                PartnershipFormScreen(
                    uiState = PartnershipUiState(
                        selectedActivityType = PartnerActivityType.ENTREPRISE,
                        activatingSpaceForPartnerId = activatingPartnerId,
                        spaceRequested = spaceChecked
                    ),
                    formConfig = config,
                    onBack = {},
                    onFieldChange = { _, _ -> },
                    onAllowPublicGmailChange = {},
                    onPickLogoClick = {},
                    onClearLogoClick = {},
                    onSpaceRequestedChange = { spaceChecked = it },
                    onSubmitClick = {},
                    isCreationLimitReached = true,
                    onViewMyPartnershipsClick = { viewMineClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // New creation blocked at limit
        composeTestRule.onNodeWithTag("partnership_form_limit_blocked_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partnership_limit_reached_message")
            .assertTextContains("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
        composeTestRule.onNodeWithTag("partnership_form_submit_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partnership_limit_view_mine_button")
            .assertTextContains("VOIR MES PARTENARIATS")
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, viewMineClicks)

        // Late space activation opens form directly with checkbox checked and 1000 F CFA total
        activatingPartnerId = "p_simple_acc"
        spaceChecked = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_form_limit_blocked_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partnership_activate_space_checkbox")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOn()
        composeTestRule.onNodeWithTag("partnership_total_fee_value")
            .performScrollTo()
            .assertTextContains("1000 F CFA")
        composeTestRule.onNodeWithTag("partnership_form_submit_button")
            .performScrollTo()
            .assertTextContains("Continuer vers le paiement (1000 F CFA)")
    }

    @Test
    fun paiementScreen_lateSpaceActivation_displays1000CfaOnly() {
        val pState = PartnershipUiState(
            selectedActivityType = PartnerActivityType.ENTREPRISE,
            activatingSpaceForPartnerId = "p_simple_acc",
            spaceRequested = true,
            formFieldValues = mapOf(
                DefaultPartnershipFormSchemas.KEY_COMPANY_NAME to "Entreprise Alpha",
                DefaultPartnershipFormSchemas.KEY_MANAGER_NAME to "Koffi",
                DefaultPartnershipFormSchemas.KEY_CITY to "Abidjan",
                DefaultPartnershipFormSchemas.KEY_PHONE to "0506616396"
            )
        )
        val uiState = FormUiState(
            isValidatedForPayment = true,
            activePaymentFlow = PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = uiState,
                    onBack = {},
                    onConfirmWavePayment = {},
                    partnershipState = pState
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payment_amount_number")
            .performScrollTo()
            .assertTextContains("1000")
    }
}


