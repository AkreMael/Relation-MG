package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.BoostAdPlatform
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.Conversation
import com.example.data.ModerationStatus
import com.example.data.ModerationVisibility
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.ProfessionalStudyProfile
import com.example.data.ServiceProvider
import com.example.data.copyBoostTextToClipboard
import com.example.data.formatBoostAdCopy
import com.example.data.launchBoostPlatform
import com.example.data.prepareBoostMediaUri
import com.example.data.toBoostPayload
import com.example.ui.components.ProfessionalStudyCard
import com.example.ui.components.ProviderDetailSheet
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class PublicationEditAndBoostUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Jpeg(): String {
        val bmp = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun providerDetailSheet_ownerCanEditOnlyDescriptions_updatesUiImmediately_nonOwnerCannotEdit() {
        var isMineState by mutableStateOf(false)
        var savedPres = ""
        var savedOpp = ""
        var currentProvider by mutableStateOf(
            ServiceProvider(
                id = "prov_1",
                ownerUid = "owner_1",
                nom = "Kouamé Électricité",
                ville = "Abidjan",
                domaine = "Bâtiment",
                metier = "Électricien",
                experience = "4 ans",
                dispo = "Disponible",
                zone = "Cocody",
                presentation = "Installation électrique initiale",
                opportunite = "Devis gratuit",
                photoDataList = listOf(sampleBase64Jpeg()),
                isOnline = true,
                visibility = ModerationVisibility.PUBLIC,
                moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ProviderDetailSheet(
                    provider = currentProvider,
                    isMine = isMineState,
                    existingConversation = null as Conversation?,
                    initialExpandComposer = false,
                    isSendingMessage = false,
                    onDismiss = {},
                    onToggleOnline = {},
                    onOpenExistingChat = {},
                    onSendServiceRequest = {},
                    onOpenPhotoPreview = { _, _ -> },
                    onUpdateDescriptions = { pres, opp, onResult ->
                        savedPres = pres
                        savedOpp = opp
                        currentProvider = currentProvider.copy(
                            presentation = pres.trim(),
                            opportunite = opp.trim()
                        )
                        onResult(true)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Non-owner sees neither edit icon nor BOOSTER LA PUBLICATION
        composeTestRule.onNodeWithTag("provider_detail_edit_description_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boost_publication_button_provider_prov_1").assertDoesNotExist()

        // Switch to owner -> boost button appears at top & edit icon is displayed
        isMineState = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boost_publication_button_provider_prov_1")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_detail_edit_description_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_description_field_presentation")
            .performTextReplacement("Installation et dépannage 24h/24")
        composeTestRule.onNodeWithTag("edit_description_field_opportunite")
            .performTextReplacement("Intervention rapide à Abidjan")
        composeTestRule.onNodeWithTag("edit_description_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Installation et dépannage 24h/24", savedPres)
        assertEquals("Intervention rapide à Abidjan", savedOpp)
        composeTestRule.onNodeWithText("Installation et dépannage 24h/24")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Intervention rapide à Abidjan")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun boutiqueScreen_detailSheet_allowsOwnerDescriptionEdit_andOpensBoostModalWithAllPlatforms() {
        val samplePhoto = sampleBase64Jpeg()
        val myListing = BoutiqueListing(
            id = "bout_1",
            ownerUid = "owner_1",
            ownerName = "Awa",
            category = BoutiqueCategory.HOTEL.name,
            title = "Hôtel Lagune",
            description = "Ancienne description hôtel",
            priceText = "40000",
            location = "Marcory",
            servicesInfo = "Wi-Fi & Piscine",
            contactPhone = "0701020304",
            showWhatsapp = true,
            totalFee = 340,
            photoDataList = listOf(samplePhoto),
            visibility = ModerationVisibility.PUBLIC,
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue
        )
        var capturedId = ""
        var capturedDesc = ""
        var capturedServices: String? = null

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueScreen(
                    currentUserId = "owner_1",
                    selectedSelectorCategory = null,
                    listingsState = StreamUiState.Success(listOf(myListing)),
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
                    myListings = listOf(myListing),
                    onUpdateListingDescriptions = { id, _, desc, svc, onResult ->
                        capturedId = id
                        capturedDesc = desc
                        capturedServices = svc
                        onResult(true)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open detail sheet by clicking card title
        composeTestRule.onNodeWithText("Hôtel Lagune").performClick()
        composeTestRule.waitForIdle()

        // Edit description icon opens modal
        composeTestRule.onNodeWithTag("boutique_detail_edit_description_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_description_field_description")
            .performTextReplacement("Suites climatisées vue lagune.")
        composeTestRule.onNodeWithTag("edit_description_field_servicesInfo")
            .performTextReplacement("Wi-Fi fibre, restaurant, piscine.")
        composeTestRule.onNodeWithTag("edit_description_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("bout_1", capturedId)
        assertEquals("Suites climatisées vue lagune.", capturedDesc)
        assertEquals("Wi-Fi fibre, restaurant, piscine.", capturedServices)
        composeTestRule.onAllNodesWithText("Suites climatisées vue lagune.")[1]
            .performScrollTo()
            .assertIsDisplayed()

        // Click BOOSTER LA PUBLICATION and verify all 5 platforms appear
        composeTestRule.onNodeWithTag("boost_publication_button_boutique_bout_1")
            .performScrollTo()
            .assertTextContains("BOOSTER LA PUBLICATION")
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boost_platform_facebook").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_platform_instagram").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_platform_tiktok").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_platform_google_ads").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_platform_whatsapp").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun professionalStudyScreen_andPartnerDetailScreen_supportDescriptionEditAndBoost() {
        val samplePhoto = sampleBase64Jpeg()
        val study = ProfessionalStudyProfile(
            id = "study_1",
            ownerUid = "owner_1",
            fullName = "Bamba Issa",
            city = "Abidjan",
            phoneWhatsapp = "0701020304",
            studyField = "Informatique",
            institution = "ESATIC",
            educationLevel = "Licence 3",
            specialty = "Android",
            skills = "Kotlin",
            experiences = "Stage mobile 6 mois",
            description = "Motivé et rigoureux",
            photoBase64 = samplePhoto,
            cvFileName = "cv.pdf",
            cvMimeType = "application/pdf",
            cvDataBase64 = "JVBERi0xLjQK",
            visibility = ModerationVisibility.PUBLIC,
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue
        )
        var editClicked = 0
        var boostClicked = 0

        composeTestRule.setContent {
            RelationMgTheme {
                ProfessionalStudyCard(
                    study = study,
                    isMine = true,
                    onDownloadCv = {},
                    onDeleteOwn = {},
                    onPreviewPhoto = {},
                    onEditDescriptionClick = { editClicked++ },
                    onBoostClick = { boostClicked++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("prof_study_edit_description_study_1").performClick()
        composeTestRule.onNodeWithTag("boost_publication_button_study_study_1")
            .assertTextContains("BOOSTER LA PUBLICATION")
            .performClick()
        assertEquals(1, editClicked)
        assertEquals(1, boostClicked)
    }

    @Test
    fun partnerDetailScreen_showsEditDescriptionAndBoostForPartnerProfileAndPublications() {
        val samplePhoto = sampleBase64Jpeg()
        val partner = PartnerPublicProfile(
            partnerId = "part_1",
            ownerUid = "owner_1",
            activityType = PartnerActivityType.ENTREPRISE.name,
            companyName = "Boutique Élégance",
            city = "Abidjan",
            publicDescription = "Vêtements tendance",
            offeredServices = "Retouches",
            offeredProducts = "Robes, costumes",
            publicPhone = "0701020304",
            logoBase64 = samplePhoto,
            publicActive = true,
            spaceEnabled = true
        )
        val pub = PartnerPublication(
            id = "ppub_1",
            partnerId = "part_1",
            ownerUid = "owner_1",
            companyName = "Boutique Élégance",
            activityType = PartnerActivityType.ENTREPRISE.name,
            categoryTag = "Nouvelle collection",
            title = "Robe Wax Premium",
            description = "Description initiale",
            hasPrice = true,
            priceText = "25000",
            city = "Cocody",
            contactPhone = "0701020304",
            showWhatsapp = true,
            photoDataList = listOf(samplePhoto),
            visibility = ModerationVisibility.PUBLIC,
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue
        )
        var updatedPubDesc = ""
        var updatedPartnerDesc = ""

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerDetailScreen(
                    partner = partner,
                    publicationsState = StreamUiState.Success(listOf(pub)),
                    onSelectPartnerForStream = {},
                    onBack = {},
                    onCallPhone = {},
                    onWhatsappPhone = {},
                    onOpenGmailEmail = { _, _ -> },
                    onOpenWebsiteUrl = {},
                    currentUserId = "owner_1",
                    onUpdatePublicationDescription = { _, desc, onResult ->
                        updatedPubDesc = desc
                        onResult(true)
                    },
                    onUpdatePartnerDescriptions = { _, desc, _, _, onResult ->
                        updatedPartnerDesc = desc
                        onResult(true)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Expand partner showcase header -> check edit + boost buttons
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_profile_edit_description_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_description_field_publicDescription")
            .performTextReplacement("Mode chic et sur-mesure à Abidjan.")
        composeTestRule.onNodeWithTag("edit_description_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Mode chic et sur-mesure à Abidjan.", updatedPartnerDesc)

        composeTestRule.onNodeWithTag("boost_publication_button_partner_profile_part_1")
            .performScrollTo()
            .assertIsDisplayed()

        // Edit partner publication description & verify immediate refresh + boost button
        composeTestRule.onNodeWithTag("partner_pub_edit_description_ppub_1")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_description_field_description")
            .performTextReplacement("Tissu wax 100% coton haute qualité.")
        composeTestRule.onNodeWithTag("edit_description_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Tissu wax 100% coton haute qualité.", updatedPubDesc)
        composeTestRule.onNodeWithText("Tissu wax 100% coton haute qualité.")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("boost_publication_button_partner_pub_ppub_1")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun boostHelper_preparesClipboardCopy_imageUri_andPlatformIntents() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val app = context as android.app.Application
        val samplePhoto = sampleBase64Jpeg()
        val listing = BoutiqueListing(
            id = "b_helper",
            category = BoutiqueCategory.VENTE.name,
            title = "PC Portable Pro",
            description = "SSD 512 Go, 16 Go RAM",
            priceText = "250000",
            location = "Plateau",
            contactPhone = "0701020304",
            showWhatsapp = true,
            photoDataList = listOf(samplePhoto)
        )
        val payload = listing.toBoostPayload()
        val adCopy = formatBoostAdCopy(payload)
        assertTrue(adCopy.contains("PC Portable Pro"))
        assertTrue(adCopy.contains("250 000 F CFA") || adCopy.contains("250000"))
        assertTrue(adCopy.contains("SSD 512 Go"))

        val imageUri = prepareBoostMediaUri(context, payload.firstImageBase64)
        assertNotNull(imageUri)

        var feedback = ""
        launchBoostPlatform(context, payload, BoostAdPlatform.FACEBOOK) { feedback = it }
        assertTrue(feedback.contains("Facebook"))
        val launchedViewIntent = shadowOf(app).nextStartedActivity
        assertNotNull(launchedViewIntent)
        assertEquals(Intent.ACTION_VIEW, launchedViewIntent.action)
        assertTrue(launchedViewIntent.dataString.orEmpty().contains("facebook.com"))

        // WhatsApp launches official WhatsApp Business URL and copies creative text
        launchBoostPlatform(context, payload, BoostAdPlatform.WHATSAPP) { feedback = it }
        assertTrue(feedback.contains("WhatsApp"))
        val whatsappIntent = shadowOf(app).nextStartedActivity
        assertNotNull(whatsappIntent)
        assertEquals(Intent.ACTION_VIEW, whatsappIntent.action)
        assertTrue(whatsappIntent.dataString.orEmpty().contains("whatsapp.com"))

        // Clipboard contains ad copy
        val copied = copyBoostTextToClipboard(context, payload)
        assertTrue(copied.contains("PC Portable Pro"))
    }
}
