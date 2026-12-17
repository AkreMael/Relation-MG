package com.example.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.ServiceProvider
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AssociatedPartnerUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Bitmap(color: Int = AndroidColor.CYAN): String {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        bitmap.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun samplePartner(
        id: String = "partner_1",
        name: String = "Agence Étoile CI"
    ) = PartnerPublicProfile(
        id = id,
        partnerId = id,
        ownerUid = "owner_$id",
        activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
        companyName = name,
        city = "Abidjan",
        logoBase64 = sampleBase64Bitmap(AndroidColor.MAGENTA),
        publicActive = true,
        spaceEnabled = true
    )

    @Test
    fun homeScreen_workerForm_addPartnerButtonExpandsSelectsAndClearsOptionalPartner() {
        val partner = samplePartner("p_home", "Horizon Services")
        var uiState by mutableStateOf(FormUiState(nom = "Kouassi", ville = "Abidjan"))

        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = uiState,
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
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
                    onSubmitClick = {},
                    onOpenSelfWorkerForm = {
                        uiState = uiState.copy(
                            workerListingTarget = WorkerListingTarget.SELF,
                            isWorkerFormPopupOpen = true
                        )
                    },
                    onCloseWorkerFormPopup = {
                        uiState = uiState.copy(isWorkerFormPopupOpen = false)
                    },
                    publicPartnersState = StreamUiState.Success(listOf(partner)),
                    onSelectWorkerPartner = { selected ->
                        uiState = uiState.copy(
                            selectedPartnerId = selected.partnerId,
                            selectedPartnerName = selected.companyName,
                            selectedPartnerLogo = selected.logoBase64
                        )
                    },
                    onClearWorkerPartner = {
                        uiState = uiState.copy(
                            selectedPartnerId = "",
                            selectedPartnerName = "",
                            selectedPartnerLogo = ""
                        )
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("home_form_toggle_header"))
        composeTestRule.onNodeWithTag("home_form_toggle_header")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("choice_self_online_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worker_add_partner_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worker_partner_list_container")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_partner_option_p_home")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("p_home", uiState.selectedPartnerId)
        assertEquals("Horizon Services", uiState.selectedPartnerName)
        composeTestRule.onNodeWithTag("worker_selected_partner_badge")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("worker_clear_partner_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("", uiState.selectedPartnerId)
        composeTestRule.onNodeWithTag("worker_selected_partner_badge").assertDoesNotExist()
    }

    @Test
    fun boutiqueForm_addPartnerButtonExpandsSelectsAndClearsOptionalPartner() {
        val partner = samplePartner("p_bout", "Prestige Auto CI")
        var bForm by mutableStateOf(BoutiqueFormState(activeCategory = BoutiqueCategory.VENTE))

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = bForm,
                    accountPhoneNumber = "0700000001",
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
                    publicPartnersState = StreamUiState.Success(listOf(partner)),
                    onSelectPartner = { selected ->
                        bForm = bForm.copy(
                            selectedPartnerId = selected.partnerId,
                            selectedPartnerName = selected.companyName,
                            selectedPartnerLogo = selected.logoBase64
                        )
                    },
                    onClearPartner = {
                        bForm = bForm.copy(
                            selectedPartnerId = "",
                            selectedPartnerName = "",
                            selectedPartnerLogo = ""
                        )
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_add_partner_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_partner_option_p_bout")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("p_bout", bForm.selectedPartnerId)
        composeTestRule.onNodeWithTag("boutique_selected_partner_badge")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("boutique_clear_partner_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("", bForm.selectedPartnerId)
    }

    @Test
    fun partnerSpaceScreen_doesNotShowAddPartnerOption() {
        val ownerPartner = samplePartner("p_owner", "Immo Soleil")
        val state = PartnershipUiState()
        val space = PartnerSpace(
            id = "p_owner",
            partnerId = "p_owner",
            ownerUid = "owner_p_owner",
            companyName = "Immo Soleil",
            spaceEnabled = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerSpaceScreen(
                    partner = ownerPartner,
                    partnerSpace = space,
                    uiState = state,
                    myPublications = emptyList(),
                    myPayments = emptyList(),
                    onBack = {},
                    onCategoryChange = {},
                    onTitleChange = {},
                    onDescriptionChange = {},
                    onHasPriceChange = {},
                    onPriceChange = {},
                    onCityChange = {},
                    onPhoneChange = {},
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

        composeTestRule.onNodeWithTag("partner_space_publish_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_space_add_partner_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("AJOUTER UN PARTENAIRE").assertDoesNotExist()
    }

    @Test
    fun apercuScreen_displaysAssociatedPartnerOnlyWhenSelected_andLogoAndNameOpenPartner() {
        val partner = samplePartner("p_apercu", "Solidaire Immo")
        val photo = sampleBase64Bitmap(AndroidColor.GREEN)
        val withPartner = ServiceProvider(
            id = "prov_with",
            ownerUid = "u1",
            nom = "Yao Marc",
            domaine = "Bâtiment",
            metier = "Maçon",
            ville = "Abidjan",
            photoDataList = listOf(photo),
            associatedPartnerId = partner.partnerId,
            associatedPartnerName = partner.companyName,
            associatedPartnerLogo = partner.logoBase64,
            visibility = "public",
            moderationStatus = "ACCEPTEE"
        )
        val withoutPartner = ServiceProvider(
            id = "prov_without",
            ownerUid = "u2",
            nom = "Koné Awa",
            domaine = "Informatique",
            metier = "Développeuse",
            ville = "Bouaké",
            photoDataList = listOf(photo),
            visibility = "public",
            moderationStatus = "ACCEPTEE"
        )
        val openedPartners = mutableListOf<String>()

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "viewer_1",
                    providersState = StreamUiState.Success(listOf(withPartner, withoutPartner)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onSendServiceRequest = { _, _, _ -> },
                    publicPartners = listOf(partner),
                    onOpenPartner = { openedPartners.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("provider_prov_with_associated_partner_row").assertIsDisplayed()
        composeTestRule.onNodeWithText("partenaire associé", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_prov_without_associated_partner_row").assertDoesNotExist()

        composeTestRule.onNodeWithTag("provider_prov_with_partner_logo").performClick()
        composeTestRule.onNodeWithTag("provider_prov_with_partner_name").performClick()
        assertEquals(listOf("p_apercu", "p_apercu"), openedPartners)
    }

    @Test
    fun boutiqueScreen_displaysAssociatedPartnerOnlyWhenSelected_andLogoAndNameOpenPartner() {
        val partner = samplePartner("p_shop", "Bati Pro")
        val photo = sampleBase64Bitmap(AndroidColor.YELLOW)
        val withPartner = BoutiqueListing(
            id = "list_with",
            ownerUid = "u1",
            category = BoutiqueCategory.VENTE.firestoreValue,
            title = "Carrelage Luxe",
            priceText = "12 000 F CFA",
            location = "Cocody",
            description = "Importé",
            photoDataList = listOf(photo),
            associatedPartnerId = partner.partnerId,
            associatedPartnerName = partner.companyName,
            associatedPartnerLogo = partner.logoBase64,
            visibility = "public",
            moderationStatus = "ACCEPTEE"
        )
        val withoutPartner = BoutiqueListing(
            id = "list_without",
            ownerUid = "u2",
            category = BoutiqueCategory.VENTE.firestoreValue,
            title = "Table bois",
            priceText = "35 000 F CFA",
            location = "Yopougon",
            description = "Artisanal",
            photoDataList = listOf(photo),
            visibility = "public",
            moderationStatus = "ACCEPTEE"
        )
        val openedPartners = mutableListOf<String>()

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueScreen(
                    currentUserId = "viewer_1",
                    selectedSelectorCategory = null,
                    listingsState = StreamUiState.Success(listOf(withPartner, withoutPartner)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSelectorCategoryChange = {},
                    onProceedToForm = {},
                    onDeleteListing = {},
                    onSendMessageToOwner = { _, _, _ -> },
                    onCallOwner = {},
                    onOpenWhatsapp = {},
                    publicPartners = listOf(partner),
                    onOpenPartner = { openedPartners.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_list_with_associated_partner_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_list_without_associated_partner_row").assertDoesNotExist()

        composeTestRule.onNodeWithTag("boutique_list_with_partner_logo").performClick()
        composeTestRule.onNodeWithTag("boutique_list_with_partner_name").performClick()
        assertEquals(listOf("p_shop", "p_shop"), openedPartners)
    }

    @Test
    fun partnerDetailScreen_displaysAssociatedPartnerBelowPhotoOnlyWhenSelected_andNavigatesOnClick() {
        val ownerPartner = samplePartner("p_main", "Maison Moderne")
        val associatedPartner = samplePartner("p_linked", "Crédit Habitat")
        val photo = sampleBase64Bitmap(AndroidColor.RED)
        val pubWithPartner = PartnerPublication(
            id = "pub_with",
            partnerId = ownerPartner.partnerId,
            ownerUid = ownerPartner.ownerUid,
            companyName = ownerPartner.companyName,
            title = "Duplex Riviera",
            description = "Disponible immédiatement",
            hasPrice = true,
            priceText = "80 000 000 F CFA",
            photoDataList = listOf(photo),
            associatedPartnerId = associatedPartner.partnerId,
            associatedPartnerName = associatedPartner.companyName,
            associatedPartnerLogo = associatedPartner.logoBase64
        )
        val pubWithoutPartner = PartnerPublication(
            id = "pub_without",
            partnerId = ownerPartner.partnerId,
            ownerUid = ownerPartner.ownerUid,
            companyName = ownerPartner.companyName,
            title = "Studio Plateau",
            description = "Proche commerces",
            hasPrice = false,
            photoDataList = listOf(photo)
        )
        val openedPartners = mutableListOf<String>()

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerDetailScreen(
                    partner = ownerPartner,
                    publicationsState = StreamUiState.Success(listOf(pubWithPartner, pubWithoutPartner)),
                    onSelectPartnerForStream = {},
                    onBack = {},
                    onCallPhone = {},
                    onWhatsappPhone = {},
                    onOpenGmailEmail = { _, _ -> },
                    onOpenWebsiteUrl = {},
                    publicPartners = listOf(ownerPartner, associatedPartner),
                    onOpenPartner = { openedPartners.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_pub_pub_with_associated_partner_row")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_pub_pub_without_associated_partner_row")
            .assertDoesNotExist()

        composeTestRule.onNodeWithTag("partner_pub_pub_with_partner_logo")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("partner_pub_pub_with_partner_name")
            .performScrollTo()
            .performClick()
        assertEquals(listOf("p_linked", "p_linked"), openedPartners)
    }

    @Test
    fun homeScreen_excludesOwnPartnerProfileForEveryPartnerAndKeepsOtherPartners() {
        val ownPartner = PartnerPublicProfile(
            id = "p_me",
            partnerId = "p_me",
            ownerUid = "partner_uid_1",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Ma Propre Entreprise",
            city = "Abidjan",
            publicActive = true,
            spaceEnabled = true
        )
        val otherPartner = PartnerPublicProfile(
            id = "p_other",
            partnerId = "p_other",
            ownerUid = "partner_uid_2",
            activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
            companyName = "Autre Agence Partenaire",
            city = "Bouaké",
            publicActive = true,
            spaceEnabled = true
        )
        var uiState by mutableStateOf(FormUiState(nom = "Kouadio", ville = "Abidjan"))

        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = uiState,
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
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
                    onSubmitClick = {},
                    onOpenSelfWorkerForm = {
                        uiState = uiState.copy(
                            workerListingTarget = WorkerListingTarget.SELF,
                            isWorkerFormPopupOpen = true
                        )
                    },
                    onCloseWorkerFormPopup = {
                        uiState = uiState.copy(isWorkerFormPopupOpen = false)
                    },
                    publicPartnersState = StreamUiState.Success(listOf(ownPartner, otherPartner)),
                    onSelectWorkerPartner = { selected ->
                        uiState = uiState.copy(
                            selectedPartnerId = selected.partnerId,
                            selectedPartnerName = selected.companyName,
                            selectedPartnerLogo = selected.logoBase64
                        )
                    },
                    onClearWorkerPartner = {
                        uiState = uiState.copy(
                            selectedPartnerId = "",
                            selectedPartnerName = "",
                            selectedPartnerLogo = ""
                        )
                    },
                    currentUserId = "partner_uid_1",
                    excludedPartnerIds = setOf("p_me")
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("home_form_toggle_header"))
        composeTestRule.onNodeWithTag("home_form_toggle_header")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("choice_self_online_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worker_add_partner_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worker_partner_option_p_me").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ma Propre Entreprise").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_partner_option_p_other")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("p_other", uiState.selectedPartnerId)
        assertEquals("Autre Agence Partenaire", uiState.selectedPartnerName)
    }

    @Test
    fun boutiqueForm_excludesOwnPartnerProfileAndAutoClearsIfPreselected() {
        val ownPartner = PartnerPublicProfile(
            id = "p_me_bout",
            partnerId = "p_me_bout",
            ownerUid = "partner_uid_99",
            activityType = PartnerActivityType.AGENCE_AUTOMOBILE.firestoreValue,
            companyName = "Mon Garage Perso",
            city = "Abidjan",
            publicActive = true,
            spaceEnabled = true
        )
        val otherPartner = PartnerPublicProfile(
            id = "p_other_bout",
            partnerId = "p_other_bout",
            ownerUid = "partner_uid_100",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Partenaire Externe",
            city = "San-Pédro",
            publicActive = true,
            spaceEnabled = true
        )
        var bForm by mutableStateOf(
            BoutiqueFormState(
                activeCategory = BoutiqueCategory.LOCATION,
                selectedPartnerId = "p_me_bout",
                selectedPartnerName = "Mon Garage Perso"
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = bForm,
                    accountPhoneNumber = "0700000001",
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
                    publicPartnersState = StreamUiState.Success(listOf(ownPartner, otherPartner)),
                    onSelectPartner = { selected ->
                        bForm = bForm.copy(
                            selectedPartnerId = selected.partnerId,
                            selectedPartnerName = selected.companyName,
                            selectedPartnerLogo = selected.logoBase64
                        )
                    },
                    onClearPartner = {
                        bForm = bForm.copy(
                            selectedPartnerId = "",
                            selectedPartnerName = "",
                            selectedPartnerLogo = ""
                        )
                    },
                    currentUserId = "partner_uid_99",
                    excludedPartnerIds = setOf("p_me_bout")
                )
            }
        }
        composeTestRule.waitForIdle()

        // Excluded preselected partner was automatically cleared
        assertEquals("", bForm.selectedPartnerId)
        composeTestRule.onNodeWithTag("boutique_selected_partner_badge").assertDoesNotExist()

        composeTestRule.onNodeWithTag("boutique_add_partner_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_partner_option_p_me_bout").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mon Garage Perso").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_partner_option_p_other_bout")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("p_other_bout", bForm.selectedPartnerId)
    }
}
