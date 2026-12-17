package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.ImmobilierTransactionMode
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class BoutiqueScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Bitmap(color: Int): String {
        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        bitmap.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun homeScreen_displaysBoutiqueButtonNextToMessagesAndMarqueeText() {
        var boutiqueClicked = false
        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = FormUiState(),
                    unreadCount = 2,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = { boutiqueClicked = true },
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

        composeTestRule.onNodeWithTag("home_boutique_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_boutique_cart_icon", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("BOUTIQUE", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("DE PUBLICATION", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("home_boutique_button").performClick()
        assertTrue(boutiqueClicked)
        composeTestRule.onNodeWithTag("home_inbox_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("news_announcement_marquee").assertExists()
    }

    @Test
    fun boutiqueForm_affichesIsolatesFieldsAndHidesPriceLocation() {
        composeTestRule.setContent {
            var includeWa by remember { mutableStateOf(false) }
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = BoutiqueCategory.AFFICHES,
                        includeWhatsapp = includeWa
                    ),
                    accountPhoneNumber = "0700112233",
                    onBack = {},
                    onTitleChange = {},
                    onPriceChange = {},
                    onPropertyTypeSelect = {},
                    onTransactionModeSelect = {},
                    onLocationChange = {},
                    onDescriptionChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onIncludeWhatsappChange = { includeWa = it },
                    onPublishClick = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("boutique_form_title").assertTextContains("Publication d'affiches")
        composeTestRule.onNodeWithTag("boutique_input_title").assertExists()
        composeTestRule.onNodeWithTag("boutique_input_description").assertExists()
        composeTestRule.onNodeWithTag("boutique_photo_dropzone").assertExists()

        // No price, propertyType, choice, or location on AFFICHES form
        composeTestRule.onNodeWithTag("boutique_input_price").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_select_property_type").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_choice_louer").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_input_location").assertDoesNotExist()

        // Default fee = 150 F CFA -> toggling WhatsApp switches to 340 F CFA
        composeTestRule.onNodeWithTag("boutique_form_tarif_text")
            .performScrollTo()
            .assertTextContains("150 F CFA", substring = true)
        composeTestRule.onNodeWithTag("boutique_whatsapp_checkbox")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("boutique_form_tarif_text")
            .performScrollTo()
            .assertTextContains("340 F CFA", substring = true)
    }

    @Test
    fun boutiqueForm_immobilierShowsPropertyTypeChoicePriceAndLocation() {
        composeTestRule.setContent {
            var mode by remember { mutableStateOf(ImmobilierTransactionMode.A_LOUER) }
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = BoutiqueCategory.IMMOBILIER,
                        transactionMode = mode
                    ),
                    accountPhoneNumber = "0506616396",
                    onBack = {},
                    onTitleChange = {},
                    onPriceChange = {},
                    onPropertyTypeSelect = {},
                    onTransactionModeSelect = { mode = it },
                    onLocationChange = {},
                    onDescriptionChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onIncludeWhatsappChange = {},
                    onPublishClick = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("boutique_select_property_type").assertExists()
        composeTestRule.onNodeWithTag("boutique_choice_louer").assertExists()
        composeTestRule.onNodeWithTag("boutique_choice_vendre").assertExists()
        composeTestRule.onNodeWithTag("boutique_input_price").assertExists()
        composeTestRule.onNodeWithTag("boutique_input_location").assertExists()
        composeTestRule.onNodeWithText("Prix de location", substring = true).assertExists()

        composeTestRule.onNodeWithTag("boutique_choice_vendre").performClick()
        composeTestRule.onNodeWithText("Prix de vente", substring = true).assertExists()
    }

    @Test
    fun paiementScreen_showsExactFeeForBoutiqueWithAndWithoutWhatsapp() {
        val stateBase = FormUiState(
            whatsapp = "0700112233",
            activePaymentFlow = PaymentFlowType.BOUTIQUE_LISTING,
            boutiqueForm = BoutiqueFormState(
                activeCategory = BoutiqueCategory.VENTE,
                title = "Machine à coudre",
                priceText = "85 000 F CFA",
                description = "Très bon état",
                includeWhatsapp = false,
                isValidatedForPayment = true
            )
        )
        val stateWhatsapp = stateBase.copy(
            boutiqueForm = stateBase.boutiqueForm.copy(includeWhatsapp = true)
        )

        composeTestRule.setContent {
            var current by remember { mutableStateOf(stateBase) }
            RelationMgTheme {
                PaiementScreen(
                    uiState = current,
                    onBack = { current = stateWhatsapp },
                    onConfirmWavePayment = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("150")
        composeTestRule.onNodeWithTag("back_button").performClick()
        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("340")
    }

    @Test
    fun boutiqueScreen_showsWhatsappIconOnlyWhenPaidAndOpensPhotoPreviewWindow() {
        val photo1 = sampleBase64Bitmap(0xFF1565C0.toInt())
        val photo2 = sampleBase64Bitmap(0xFFFF7300.toInt())

        val listingWithoutWa = BoutiqueListing(
            id = "b1",
            ownerUid = "me",
            ownerName = "Fabio",
            category = BoutiqueCategory.LOCATION.firestoreValue,
            title = "Groupe électrogène",
            description = "Location pour vos événements.",
            priceText = "20 000 FCFA",
            contactPhone = "0701020304",
            showWhatsapp = false,
            totalFee = 150L,
            photoDataList = listOf(photo1, photo2)
        )
        val listingWithWa = BoutiqueListing(
            id = "b2",
            ownerUid = "other",
            ownerName = "Sara Immo",
            category = BoutiqueCategory.IMMOBILIER.firestoreValue,
            title = "Appartement 3 pièces",
            description = "Disponible immédiatement à Cocody.",
            priceText = "250 000 FCFA / mois",
            propertyType = "Appartement",
            transactionType = ImmobilierTransactionMode.A_LOUER.firestoreValue,
            location = "Cocody",
            contactPhone = "0506616396",
            showWhatsapp = true,
            totalFee = 340L,
            photoDataList = listOf(photo1)
        )

        var dialedPhone = ""
        var whatsappPhone = ""
        var selectedCat: BoutiqueCategory? = null
        var proceedCalled = false

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueScreen(
                    currentUserId = "me",
                    selectedSelectorCategory = selectedCat,
                    listingsState = StreamUiState.Success(listOf(listingWithoutWa, listingWithWa)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSelectorCategoryChange = { selectedCat = it },
                    onProceedToForm = { proceedCalled = true },
                    onDeleteListing = {},
                    onSendMessageToOwner = { _, _, _ -> },
                    onCallOwner = { dialedPhone = it },
                    onOpenWhatsapp = { whatsappPhone = it }
                )
            }
        }

        // Card b1 (mine, no WhatsApp): delete icon visible, message visible, call + whatsapp ABSENT
        composeTestRule.onNodeWithTag("delete_boutique_button_b1").assertExists()
        composeTestRule.onNodeWithTag("boutique_message_icon_b1").assertExists()
        composeTestRule.onNodeWithTag("boutique_call_icon_b1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_whatsapp_icon_b1").assertDoesNotExist()

        // Card b2 (other user, WhatsApp paid): delete icon ABSENT, message + whatsapp + call ALL present
        composeTestRule.onNodeWithTag("delete_boutique_button_b2").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_message_icon_b2").assertExists()
        composeTestRule.onNodeWithTag("boutique_whatsapp_icon_b2").assertExists().performClick()
        assertEquals("0506616396", whatsappPhone)
        composeTestRule.onNodeWithTag("boutique_call_icon_b2").assertExists().performClick()
        assertEquals("0506616396", dialedPhone)

        // Single "FAIRE UN CHOIX DE PUBLICATION" button opens modal grid and selects category directly
        composeTestRule.onNodeWithTag("boutique_choose_publication_button")
            .assertIsDisplayed()
            .assertTextContains("FAIRE UN CHOIX DE PUBLICATION")
            .performClick()
        composeTestRule.onNodeWithTag("boutique_category_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_category_picker_title")
            .assertTextContains("CHOISISSEZ UN TITRE DE PUBLICATION")
        composeTestRule.onNodeWithTag("boutique_category_grid_item_LOCATION")
            .assertIsDisplayed()
            .performClick()
        assertEquals(BoutiqueCategory.LOCATION, selectedCat)
        assertTrue(proceedCalled)
        composeTestRule.onNodeWithTag("boutique_category_picker_dialog").assertDoesNotExist()

        // Search toggle expands search input cleanly
        composeTestRule.onNodeWithTag("boutique_search_toggle").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("boutique_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_search_toggle").performClick()
        composeTestRule.onNodeWithTag("boutique_search_input").assertDoesNotExist()

        // Photo preview window opens centered on Boutique photo click and closes with X icon
        composeTestRule.onNodeWithTag("boutique_photo_b1_0").performClick()
        composeTestRule.onNodeWithTag("photo_preview_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_preview_pager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_preview_close_button").performClick()
        composeTestRule.onNodeWithTag("photo_preview_window").assertDoesNotExist()
    }

    @Test
    fun boutiqueScreen_categoryPickerDisplaysAllSevenCategoriesAndProceedsOnClick() {
        var selectedCat: BoutiqueCategory? = null
        var proceedCalled = false
        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueScreen(
                    currentUserId = "me",
                    selectedSelectorCategory = selectedCat,
                    listingsState = StreamUiState.Success(emptyList()),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSelectorCategoryChange = { selectedCat = it },
                    onProceedToForm = { proceedCalled = true },
                    onDeleteListing = {},
                    onSendMessageToOwner = { _, _, _ -> },
                    onCallOwner = {},
                    onOpenWhatsapp = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("boutique_choose_publication_button").performClick()
        composeTestRule.onNodeWithTag("boutique_category_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_category_grid_item_AFFICHES")
            .assertTextContains("Affiches")
        composeTestRule.onNodeWithTag("boutique_category_grid_item_LOCATION")
            .assertTextContains("Location")
        composeTestRule.onNodeWithTag("boutique_category_grid_item_VENTE")
            .assertTextContains("Vente")
        composeTestRule.onNodeWithTag("boutique_category_grid_item_IMMOBILIER")
            .assertTextContains("Immobilier")
        composeTestRule.onNodeWithTag("boutique_category_grid_item_RESIDENCE")
            .assertTextContains("Résidence")
        composeTestRule.onNodeWithTag("boutique_category_grid_item_HOTEL")
            .assertTextContains("Hôtel")
        composeTestRule.onNodeWithTag("boutique_category_grid_item_RESTAURANT")
            .assertTextContains("Restaurant")
            .performClick()
        assertEquals(BoutiqueCategory.RESTAURANT, selectedCat)
        assertTrue(proceedCalled)

        composeTestRule.onNodeWithTag("boutique_filter_residence").assertExists()
        composeTestRule.onNodeWithTag("boutique_filter_hotel").assertExists()
        composeTestRule.onNodeWithTag("boutique_filter_restaurant").assertExists()
    }

    @Test
    fun boutiqueForm_residenceSupportsPassageAndNueNuitSimultaneouslyWithSeparatePrices() {
        composeTestRule.setContent {
            var hasPassage by remember { mutableStateOf(false) }
            var passagePrice by remember { mutableStateOf("") }
            var hasJournee by remember { mutableStateOf(false) }
            var journeePrice by remember { mutableStateOf("") }
            var includeWa by remember { mutableStateOf(false) }

            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = BoutiqueCategory.RESIDENCE,
                        hasPassage = hasPassage,
                        passagePrice = passagePrice,
                        hasJournee = hasJournee,
                        journeePrice = journeePrice,
                        includeWhatsapp = includeWa
                    ),
                    accountPhoneNumber = "0700112233",
                    onBack = {},
                    onTitleChange = {},
                    onPriceChange = {},
                    onPropertyTypeSelect = {},
                    onTransactionModeSelect = {},
                    onLocationChange = {},
                    onDescriptionChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onIncludeWhatsappChange = { includeWa = it },
                    onPublishClick = {},
                    onHasPassageChange = { hasPassage = it },
                    onPassagePriceChange = { passagePrice = it },
                    onHasJourneeChange = { hasJournee = it },
                    onJourneePriceChange = { journeePrice = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("boutique_form_title").assertTextContains("résidence")
        composeTestRule.onNodeWithText("Désignation de la résidence", substring = true).assertExists()
        composeTestRule.onNodeWithTag("boutique_checkbox_passage").assertExists()
        composeTestRule.onNodeWithTag("boutique_checkbox_journee").assertTextContains("Nue nuit", substring = true)

        // Price fields hidden until checked
        composeTestRule.onNodeWithTag("boutique_input_passage_price").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_input_journee_price").assertDoesNotExist()

        // Check both Passage and Nue nuit simultaneously -> both separate price inputs appear
        composeTestRule.onNodeWithTag("boutique_checkbox_passage").performClick()
        composeTestRule.onNodeWithTag("boutique_input_passage_price").assertExists()
        composeTestRule.onNodeWithTag("boutique_checkbox_journee").performClick()
        composeTestRule.onNodeWithTag("boutique_input_journee_price").assertExists()
        composeTestRule.onNodeWithText("Prix du passage", substring = true).assertExists()
        composeTestRule.onNodeWithText("Prix de la journée", substring = true).assertExists()

        // Must NOT show Hotel-only services or Immobilier-only fields
        composeTestRule.onNodeWithTag("boutique_input_services_info").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_select_property_type").assertDoesNotExist()

        // Payment pricing unchanged (150 F CFA / 340 F CFA)
        composeTestRule.onNodeWithTag("boutique_form_tarif_text")
            .performScrollTo()
            .assertTextContains("150 F CFA", substring = true)
        composeTestRule.onNodeWithTag("boutique_whatsapp_checkbox")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("boutique_form_tarif_text")
            .performScrollTo()
            .assertTextContains("340 F CFA", substring = true)
    }

    @Test
    fun boutiqueForm_hotelShowsPassageJourneeNameDescriptionLocationServicesAndPhotos() {
        composeTestRule.setContent {
            var hasPassage by remember { mutableStateOf(false) }
            var hasJournee by remember { mutableStateOf(false) }

            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = BoutiqueCategory.HOTEL,
                        hasPassage = hasPassage,
                        hasJournee = hasJournee
                    ),
                    accountPhoneNumber = "0700112233",
                    onBack = {},
                    onTitleChange = {},
                    onPriceChange = {},
                    onPropertyTypeSelect = {},
                    onTransactionModeSelect = {},
                    onLocationChange = {},
                    onDescriptionChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onIncludeWhatsappChange = {},
                    onPublishClick = {},
                    onHasPassageChange = { hasPassage = it },
                    onHasJourneeChange = { hasJournee = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("boutique_form_title").assertTextContains("hôtel")
        composeTestRule.onNodeWithText("Nom de l'hôtel", substring = true).assertExists()
        composeTestRule.onNodeWithTag("boutique_checkbox_passage").assertExists()
        composeTestRule.onNodeWithTag("boutique_checkbox_journee").assertTextContains("Journée", substring = true)
        composeTestRule.onNodeWithTag("boutique_input_location").assertExists()
        composeTestRule.onNodeWithText("Description et présentation", substring = true).assertExists()
        composeTestRule.onNodeWithTag("boutique_input_services_info").assertExists()
        composeTestRule.onNodeWithText("Informations sur les services proposés", substring = true).assertExists()
        composeTestRule.onNodeWithTag("boutique_photo_dropzone").assertExists()

        // Both Passage and Journée can be checked simultaneously
        composeTestRule.onNodeWithTag("boutique_checkbox_passage").performClick()
        composeTestRule.onNodeWithTag("boutique_checkbox_journee").performClick()
        composeTestRule.onNodeWithTag("boutique_input_passage_price").assertExists()
        composeTestRule.onNodeWithTag("boutique_input_journee_price").assertExists()
    }

    @Test
    fun boutiqueForm_restaurantShowsNameDescriptionAndTarifsWithoutLocationOrStayFormulas() {
        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = BoutiqueCategory.RESTAURANT
                    ),
                    accountPhoneNumber = "0700112233",
                    onBack = {},
                    onTitleChange = {},
                    onPriceChange = {},
                    onPropertyTypeSelect = {},
                    onTransactionModeSelect = {},
                    onLocationChange = {},
                    onDescriptionChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onIncludeWhatsappChange = {},
                    onPublishClick = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("boutique_form_title").assertTextContains("Restaurant")
        composeTestRule.onNodeWithText("Nom du restaurant", substring = true).assertExists()
        composeTestRule.onNodeWithText("Tarifs", substring = true).assertExists()
        composeTestRule.onNodeWithText("Description", substring = true).assertExists()
        composeTestRule.onNodeWithTag("boutique_input_title").assertExists()
        composeTestRule.onNodeWithTag("boutique_input_price").assertExists()
        composeTestRule.onNodeWithTag("boutique_input_description").assertExists()
        composeTestRule.onNodeWithTag("boutique_photo_dropzone").assertExists()

        // Isolated: no residence/hotel checkboxes, no services, no immobilier dropdown
        composeTestRule.onNodeWithTag("boutique_checkbox_passage").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_checkbox_journee").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_input_services_info").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_input_location").assertDoesNotExist()
    }

    @Test
    fun paiementScreen_displaysHotelAndRestaurantRecapWithUnchangedFees() {
        val hotelState = FormUiState(
            whatsapp = "0700112233",
            activePaymentFlow = PaymentFlowType.BOUTIQUE_LISTING,
            boutiqueForm = BoutiqueFormState(
                activeCategory = BoutiqueCategory.HOTEL,
                title = "Hôtel Étoile",
                location = "Cocody",
                hasPassage = true,
                passagePrice = "15 000 F CFA",
                hasJournee = true,
                journeePrice = "40 000 F CFA",
                description = "Hôtel calme et moderne.",
                servicesInfo = "Wifi, Petit-déjeuner",
                includeWhatsapp = false,
                isValidatedForPayment = true
            )
        )
        val restaurantState = FormUiState(
            whatsapp = "0700112233",
            activePaymentFlow = PaymentFlowType.BOUTIQUE_LISTING,
            boutiqueForm = BoutiqueFormState(
                activeCategory = BoutiqueCategory.RESTAURANT,
                title = "Chez Tantie",
                priceText = "Plats dès 2 500 F CFA",
                description = "Spécialités ivoiriennes.",
                includeWhatsapp = true,
                isValidatedForPayment = true
            )
        )

        composeTestRule.setContent {
            var state by remember { mutableStateOf(hotelState) }
            RelationMgTheme {
                PaiementScreen(
                    uiState = state,
                    onBack = { state = restaurantState },
                    onConfirmWavePayment = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("150")
        composeTestRule.onNodeWithText("hôtel").assertExists()
        composeTestRule.onNodeWithText("Hôtel Étoile").assertExists()
        composeTestRule.onNodeWithText("15 000 F CFA").assertExists()
        composeTestRule.onNodeWithText("40 000 F CFA").assertExists()
        composeTestRule.onNodeWithText("Wifi, Petit-déjeuner").assertExists()

        composeTestRule.onNodeWithTag("back_button").performClick()
        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("340")
        composeTestRule.onNodeWithText("Restaurant").assertExists()
        composeTestRule.onNodeWithText("Chez Tantie").assertExists()
        composeTestRule.onNodeWithText("Plats dès 2 500 F CFA").assertExists()
    }
}
