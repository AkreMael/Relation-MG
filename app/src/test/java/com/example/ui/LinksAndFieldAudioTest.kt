package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.ImageCompressionHelper
import com.example.data.ImmobilierTransactionMode
import com.example.data.ModerationStatus
import com.example.data.ModerationVisibility
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnershipFormConfig
import com.example.data.PartnershipFormFieldSpec
import com.example.data.ProfessionalStudyProfile
import com.example.data.PublicationWhatsappSharePayload
import com.example.data.ServiceProvider
import com.example.data.buildWhatsappDirectViewIntents
import com.example.data.buildWhatsappUri
import com.example.data.detectLinkPlatformLabel
import com.example.data.formatPublicationWhatsappPrefillMessage
import com.example.data.formatPublicationWhatsappShareMessage
import com.example.data.normalizeExternalUrl
import com.example.data.normalizeWhatsappInternationalDigits
import com.example.data.openWhatsappForPublication
import com.example.data.sanitizeExternalUrlForStorage
import com.example.data.toWhatsappSharePayload
import com.example.ui.components.LocalFieldSpeechHandler
import com.example.ui.components.ProviderDetailSheet
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class LinksAndFieldAudioTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun linkUtils_normalizesAndDetectsPlatformLabelsSafely() {
        assertNull(normalizeExternalUrl(""))
        assertNull(normalizeExternalUrl("   "))
        assertNull(normalizeExternalUrl("javascript:alert(1)"))
        assertNull(normalizeExternalUrl("data:text/html,hi"))
        assertNull(normalizeExternalUrl("pas un lien"))

        assertEquals("https://maps.app.goo.gl/xyz", normalizeExternalUrl("maps.app.goo.gl/xyz"))
        assertEquals("https://www.tiktok.com/@shop", sanitizeExternalUrlForStorage("  https://www.tiktok.com/@shop "))
        assertEquals("", sanitizeExternalUrlForStorage("javascript:void(0)"))

        assertEquals("Facebook", detectLinkPlatformLabel("https://www.facebook.com/relationmg"))
        assertEquals("Facebook", detectLinkPlatformLabel("fb.watch/demo"))
        assertEquals("TikTok", detectLinkPlatformLabel("https://www.tiktok.com/@relationmg"))
        assertEquals("Instagram", detectLinkPlatformLabel("https://instagram.com/relationmg"))
        assertEquals("YouTube", detectLinkPlatformLabel("https://youtu.be/demo123"))
        assertEquals("WhatsApp", detectLinkPlatformLabel("https://wa.me/22507000000"))
        assertEquals("VISITER LE LIEN", detectLinkPlatformLabel("https://mon-site-entreprise.ci/offres"))
    }

    @Test
    fun boutiqueForm_showsOptionalLocationAndSocialLinksAcrossCategoriesAndAudioWorks() {
        val spokenTexts = mutableListOf<String>()
        var currentCategory by mutableStateOf(BoutiqueCategory.AFFICHES)
        var locationLink by mutableStateOf("")
        var socialLink by mutableStateOf("")

        composeTestRule.setContent {
            RelationMgTheme {
                CompositionLocalProvider(LocalFieldSpeechHandler provides { spokenTexts.add(it) }) {
                    BoutiqueFormScreen(
                        boutiqueForm = BoutiqueFormState(
                            activeCategory = currentCategory,
                            locationLink = locationLink,
                            socialLink = socialLink
                        ),
                        accountPhoneNumber = "0700112233",
                        onBack = {},
                        onTitleChange = {},
                        onPriceChange = {},
                        onPropertyTypeSelect = {},
                        onTransactionModeSelect = {},
                        onLocationChange = {},
                        onLocationLinkChange = { locationLink = it },
                        onSocialLinkChange = { socialLink = it },
                        onDescriptionChange = {},
                        onPickPhotos = {},
                        onRemovePhoto = {},
                        onIncludeWhatsappChange = {},
                        onPublishClick = {}
                    )
                }
            }
        }

        listOf(
            BoutiqueCategory.AFFICHES,
            BoutiqueCategory.VENTE,
            BoutiqueCategory.IMMOBILIER,
            BoutiqueCategory.RESIDENCE
        ).forEach { cat ->
            currentCategory = cat
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("boutique_input_location_link")
                .performScrollTo()
                .assertIsDisplayed()
            composeTestRule.onNodeWithTag("boutique_input_social_link")
                .performScrollTo()
                .assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("boutique_input_location_link")
            .performScrollTo()
            .performTextInput("https://maps.google.com/?q=5.34,-4.01")
        composeTestRule.onNodeWithTag("boutique_input_social_link")
            .performScrollTo()
            .performTextInput("https://www.tiktok.com/@boutique")
        assertEquals("https://maps.google.com/?q=5.34,-4.01", locationLink)
        assertEquals("https://www.tiktok.com/@boutique", socialLink)

        composeTestRule.onNodeWithTag("boutique_audio_location_link")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("boutique_audio_social_link")
            .performScrollTo()
            .performClick()

        assertTrue(spokenTexts.any { it.contains("localisation", ignoreCase = true) })
        assertTrue(spokenTexts.any { it.contains("réseau social", ignoreCase = true) })
    }

    @Test
    fun homeFormAndLoginAndPartnerSpace_audioIconsSpeakExactFieldLabels() {
        val spokenTexts = mutableListOf<String>()
        var locationLink by mutableStateOf("")
        var socialLink by mutableStateOf("")
        var isPopupOpen by mutableStateOf(false)

        composeTestRule.setContent {
            RelationMgTheme {
                CompositionLocalProvider(LocalFieldSpeechHandler provides { spokenTexts.add(it) }) {
                    HomeScreen(
                        uiState = FormUiState(
                            workerListingTarget = WorkerListingTarget.RELATIVE,
                            isWorkerFormPopupOpen = isPopupOpen,
                            locationLink = locationLink,
                            socialLink = socialLink
                        ),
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
                        onLocationLinkChange = { locationLink = it },
                        onSocialLinkChange = { socialLink = it },
                        onSubmitClick = {},
                        onOpenRelativeWorkerForm = { isPopupOpen = true },
                        onCloseWorkerFormPopup = { isPopupOpen = false }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("home_form_toggle_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("choice_relative_online_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_audio_nom", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("home_audio_whatsapp", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("home_input_location_link")
            .performScrollTo()
            .performTextInput("https://maps.app.goo.gl/test")
        composeTestRule.onNodeWithTag("home_audio_location_link")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("home_audio_social_link")
            .performScrollTo()
            .performClick()

        assertEquals("https://maps.app.goo.gl/test", locationLink)
        assertTrue(spokenTexts.any { it.contains("nom", ignoreCase = true) })
        assertTrue(spokenTexts.any { it.contains("téléphone", ignoreCase = true) || it.contains("WhatsApp", ignoreCase = true) })
        assertTrue(spokenTexts.any { it.contains("localisation", ignoreCase = true) })
        assertTrue(spokenTexts.any { it.contains("site", ignoreCase = true) })
    }

    @Test
    fun partnerForms_dynamicAdminFieldAndSpaceLinksSpeakAndEdit() {
        val spokenTexts = mutableListOf<String>()
        val dynamicField = PartnershipFormFieldSpec(
            id = "custom_rccm_1234",
            label = "Numéro RCCM entreprise",
            placeholder = "CI-ABJ-2026",
            fieldType = "TEXT",
            requiredField = false,
            privateField = true,
            sortOrder = 1
        )
        val config = PartnershipFormConfig(
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            fields = listOf(dynamicField)
        )
        var screenMode by mutableStateOf("FORM")
        var pubLoc by mutableStateOf("")
        var pubSocial by mutableStateOf("")

        val partner = PartnerPublicProfile(
            id = "p_test",
            partnerId = "p_test",
            ownerUid = "u1",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Entreprise Test",
            city = "Abidjan",
            publicPhone = "0701020304",
            publicActive = true,
            spaceEnabled = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                CompositionLocalProvider(LocalFieldSpeechHandler provides { spokenTexts.add(it) }) {
                    if (screenMode == "FORM") {
                        PartnershipFormScreen(
                            uiState = PartnershipUiState(),
                            formConfig = config,
                            onBack = {},
                            onFieldChange = { _, _ -> },
                            onAllowPublicGmailChange = {},
                            onPickLogoClick = {},
                            onClearLogoClick = {},
                            onSpaceRequestedChange = {},
                            onSubmitClick = {}
                        )
                    } else {
                        PartnerSpaceScreen(
                            partner = partner,
                            partnerSpace = PartnerSpace(
                                partnerId = "p_test",
                                ownerUid = "u1",
                                spaceEnabled = true
                            ),
                            uiState = PartnershipUiState(
                                pubLocationLink = pubLoc,
                                pubSocialLink = pubSocial
                            ),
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
                            onLocationLinkChange = { pubLoc = it },
                            onSocialLinkChange = { pubSocial = it },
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
            }
        }

        composeTestRule.onNodeWithTag("partnership_audio_custom_rccm_1234")
            .performScrollTo()
            .performClick()
        assertTrue(spokenTexts.contains("Numéro RCCM entreprise"))

        screenMode = "SPACE"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_space_location_link_input")
            .performScrollTo()
            .performTextInput("https://maps.google.com/?q=Abidjan")
        composeTestRule.onNodeWithTag("partner_space_social_link_input")
            .performScrollTo()
            .performTextInput("https://www.instagram.com/relationmg")
        composeTestRule.onNodeWithTag("partner_space_audio_title", useUnmergedTree = true)
            .performScrollTo()
            .performClick()

        assertEquals("https://maps.google.com/?q=Abidjan", pubLoc)
        assertEquals("https://www.instagram.com/relationmg", pubSocial)
        assertTrue(spokenTexts.any { it.contains("Titre de la publication", ignoreCase = true) })
    }

    @Test
    fun detailViews_showFriendlyLabelsNeverRawUrlsAndHideWhenBlank() {
        val openedUrls = mutableListOf<String>()
        var showLinks by mutableStateOf(true)
        var activeView by mutableStateOf("PROVIDER")

        composeTestRule.setContent {
            RelationMgTheme {
                when (activeView) {
                    "PROVIDER" -> {
                        ProviderDetailSheet(
                            provider = ServiceProvider(
                                id = "prov1",
                                ownerUid = "other",
                                nom = "Kouassi",
                                ville = "Abidjan",
                                metier = "Plombier",
                                domaine = "Bâtiment",
                                locationLink = if (showLinks) "https://maps.app.goo.gl/abc" else "",
                                socialLink = if (showLinks) "https://www.facebook.com/kouassi.pro" else "",
                                isOnline = true
                            ),
                            isMine = false,
                            existingConversation = null,
                            initialExpandComposer = false,
                            isSendingMessage = false,
                            onDismiss = {},
                            onToggleOnline = {},
                            onOpenExistingChat = {},
                            onSendServiceRequest = {},
                            onOpenPhotoPreview = { _, _ -> },
                            onOpenExternalUrl = { openedUrls.add(it) }
                        )
                    }
                    "BOUTIQUE" -> {
                        BoutiqueScreen(
                            currentUserId = "viewer",
                            selectedSelectorCategory = null,
                            listingsState = StreamUiState.Success(
                                listOf(
                                    BoutiqueListing(
                                        id = "b1",
                                        ownerUid = "owner1",
                                        category = BoutiqueCategory.VENTE.firestoreValue,
                                        title = "Téléphone Pro",
                                        priceText = "95000",
                                        description = "Neuf",
                                        contactPhone = "0700000001",
                                        locationLink = if (showLinks) "https://maps.google.com/?q=Cocody" else "",
                                        socialLink = if (showLinks) "https://www.tiktok.com/@ventes" else ""
                                    )
                                )
                            ),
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
                            onOpenExternalUrl = { openedUrls.add(it) }
                        )
                    }
                    "PARTNER" -> {
                        val partner = PartnerPublicProfile(
                            id = "p1",
                            partnerId = "p1",
                            ownerUid = "owner_p1",
                            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                            companyName = "Maison Lumière",
                            city = "Abidjan",
                            publicPhone = "0701010101",
                            website = if (showLinks) "https://www.instagram.com/maisonlumiere" else "",
                            publicActive = true
                        )
                        PartnerDetailScreen(
                            partner = partner,
                            publicationsState = StreamUiState.Success(
                                listOf(
                                    PartnerPublication(
                                        id = "pub1",
                                        partnerId = "p1",
                                        ownerUid = "owner_p1",
                                        title = "Promo Salon",
                                        description = "Remise spéciale",
                                        locationLink = if (showLinks) "https://maps.app.goo.gl/salon" else "",
                                        socialLink = if (showLinks) "https://mon-site-salon.ci" else ""
                                    )
                                )
                            ),
                            onSelectPartnerForStream = {},
                            onBack = {},
                            onCallPhone = {},
                            onWhatsappPhone = {},
                            onOpenGmailEmail = { _, _ -> },
                            onOpenWebsiteUrl = { openedUrls.add(it) }
                        )
                    }
                }
            }
        }

        // 1. ProviderDetailSheet with links: shows "Localisation" + "Internet" (cd "VOIR LA LOCALISATION" + "Facebook"), never raw URL
        composeTestRule.onNodeWithTag("provider_detail_prov1_location_link_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText("Localisation").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("VOIR LA LOCALISATION").assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_detail_prov1_social_link_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText("Internet").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Facebook").assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_detail_call_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("provider_detail_whatsapp_button").assertDoesNotExist()
        assertEquals(0, composeTestRule.onAllNodesWithText("https://", substring = true).fetchSemanticsNodes().size)
        assertEquals(
            listOf("https://maps.app.goo.gl/abc", "https://www.facebook.com/kouassi.pro"),
            openedUrls
        )

        // 2. BoutiqueScreen -> BoutiqueListingDetailSheet with links: shows "Localisation" + "Internet" (cd "TikTok")
        openedUrls.clear()
        activeView = "BOUTIQUE"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("boutique_card_b1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("boutique_detail_b1_location_link_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("boutique_detail_b1_social_link_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText("Localisation").assertIsDisplayed()
        composeTestRule.onNodeWithText("Internet").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("TikTok").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("https://", substring = true).fetchSemanticsNodes().size)
        assertEquals(
            listOf("https://maps.google.com/?q=Cocody", "https://www.tiktok.com/@ventes"),
            openedUrls
        )

        // 3. PartnerDetailScreen + PublicPartnerPublicationCard: shows "Instagram" (header), "Localisation", "Internet" (cd "VISITER LE LIEN")
        openedUrls.clear()
        activeView = "PARTNER"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_detail_info_toggle_header").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_detail_website_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText("Instagram").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_pub_detail_pub1_location_link_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("partner_pub_detail_pub1_social_link_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText("Localisation").assertIsDisplayed()
        composeTestRule.onNodeWithText("Internet").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("VISITER LE LIEN").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("https://", substring = true).fetchSemanticsNodes().size)
        assertEquals(
            listOf(
                "https://www.instagram.com/maisonlumiere",
                "https://maps.app.goo.gl/salon",
                "https://mon-site-salon.ci"
            ),
            openedUrls
        )

        // 4. When links are empty, link buttons must not be rendered
        showLinks = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_detail_website_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_pub_detail_pub1_location_link_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_pub_detail_pub1_social_link_button").assertDoesNotExist()
    }

    @Test
    fun whatsappPublicationPrefill_buildsExactWaMeUriAndDispatchesTitlesFromBoutiqueAndApercu() {
        val message = formatPublicationWhatsappPrefillMessage(
            publicationTitle = "Villa Duplex Cocody"
        )
        assertEquals(
            "Bonjour, je vous contacte depuis RELATION MG. Je suis intéressé(e) par votre service : Villa Duplex Cocody. J'aimerais avoir plus d'informations.",
            message
        )
        val uri = buildWhatsappUri(rawPhone = "0506616396", prefilledMessage = message)
        assertEquals("https", uri?.scheme)
        assertEquals("wa.me", uri?.host)
        assertEquals("/2250506616396", uri?.path)
        assertEquals(message, uri?.getQueryParameter("text"))

        val boutiqueCaptured = mutableListOf<Pair<String, String>>()
        val apercuCaptured = mutableListOf<Pair<String, String>>()

        val listing = BoutiqueListing(
            id = "b_wa",
            ownerUid = "owner_1",
            ownerName = "Awa",
            category = BoutiqueCategory.RESIDENCE.firestoreValue,
            title = "Résidence Riviera 3",
            priceText = "35000",
            contactPhone = "0708091011",
            showWhatsapp = true
        )
        val provider = ServiceProvider(
            id = "p_wa",
            ownerUid = "owner_2",
            nom = "Kouassi Paul",
            metier = "Électricien bâtiment",
            domaine = "Bâtiment",
            contactPhone = "0544556677",
            ownerPhone = "0544556677",
            showWhatsapp = true,
            isOnline = true
        )

        var showBoutique by mutableStateOf(true)
        composeTestRule.setContent {
            RelationMgTheme {
                if (showBoutique) {
                    BoutiqueScreen(
                        currentUserId = "viewer",
                        selectedSelectorCategory = BoutiqueCategory.RESIDENCE,
                        listingsState = StreamUiState.Success(listOf(listing)),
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
                        onOpenWhatsappWithTitle = { phone, title ->
                            boutiqueCaptured.add(phone to title)
                        }
                    )
                } else {
                    ApercuScreen(
                        currentUserId = "viewer",
                        providersState = StreamUiState.Success(listOf(provider)),
                        conversations = emptyList(),
                        unreadCount = 0,
                        isSendingMessage = false,
                        onBack = {},
                        onOpenInbox = {},
                        onOpenConversation = {},
                        onToggleOnline = {},
                        onDeleteProvider = {},
                        onSendServiceRequest = { _, _, _ -> },
                        onOpenWhatsappWithTitle = { phone, title ->
                            apercuCaptured.add(phone to title)
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_whatsapp_icon_b_wa").performClick()
        assertEquals(listOf("0708091011" to "Résidence Riviera 3"), boutiqueCaptured)

        showBoutique = false
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("provider_whatsapp_icon_p_wa").performClick()
        assertEquals(listOf("0544556677" to "Électricien bâtiment"), apercuCaptured)
    }

    @Test
    fun whatsappPublicationShare_attachesFirstImageAndAllFicheDetailsAcrossAllPublicationScreens() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val sampleBmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val jpegBytes = ByteArrayOutputStream().use { out ->
            sampleBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.toByteArray()
        }
        sampleBmp.recycle()
        val firstPhotoBase64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        // 1. Verify Boutique payload & formatted share message + FileProvider URI + ACTION_SEND Intent
        val listing = BoutiqueListing(
            id = "b_share_1",
            ownerUid = "owner_b",
            ownerName = "Awa Koné",
            category = BoutiqueCategory.IMMOBILIER.firestoreValue,
            transactionType = ImmobilierTransactionMode.A_LOUER.firestoreValue,
            title = "Appartement Standing Riviera",
            propertyType = "Appartement",
            priceText = "300000",
            location = "Abidjan Cocody",
            description = "3 pièces lumineuses avec balcon.",
            servicesInfo = "Sécurité 24h/24, parking",
            contactPhone = "0708091011",
            showWhatsapp = true,
            photoDataList = listOf(firstPhotoBase64, "ignored_second_photo")
        )
        val listingPayload = listing.toWhatsappSharePayload("Immobilier à louer")
        assertEquals(firstPhotoBase64, listingPayload.firstImageBase64)
        assertEquals("Appartement Standing Riviera", listingPayload.title)
        val formattedListingMsg = formatPublicationWhatsappShareMessage(context, listingPayload)
        assertTrue(
            formattedListingMsg.startsWith(
                "Bonjour, je vous contacte depuis RELATION MG concernant votre publication. Je souhaiterais avoir plus d'informations."
            )
        )
        assertTrue(formattedListingMsg.contains("Titre : Appartement Standing Riviera"))
        assertTrue(formattedListingMsg.contains("Catégorie : Immobilier à louer"))
        assertTrue(formattedListingMsg.contains("Propriétaire : Awa Koné"))
        assertTrue(formattedListingMsg.contains("300000 CFA"))
        assertTrue(formattedListingMsg.contains("Abidjan Cocody"))
        assertTrue(formattedListingMsg.contains("3 pièces lumineuses avec balcon."))
        assertTrue(formattedListingMsg.contains("Sécurité 24h/24, parking"))

        val imageUri = ImageCompressionHelper.createWhatsappShareImageUri(
            context = context,
            rawBase64 = listingPayload.firstImageBase64
        )
        assertTrue(imageUri != null && imageUri.scheme == "content")
        val digits = normalizeWhatsappInternationalDigits(listingPayload.phone)
        assertEquals("2250708091011", digits)
        assertTrue(formattedListingMsg.contains("0708091011"))
        val directIntents = buildWhatsappDirectViewIntents(
            rawPhone = listingPayload.phone,
            prefilledMessage = formattedListingMsg,
            addNewTaskFlag = true
        )
        assertTrue(directIntents.isNotEmpty())
        assertTrue(directIntents.all { it.action == Intent.ACTION_VIEW })
        val firstIntent = directIntents.first()
        assertEquals("com.whatsapp", firstIntent.`package`)
        assertEquals("whatsapp", firstIntent.data?.scheme)
        assertEquals("send", firstIntent.data?.host)
        assertEquals("2250708091011", firstIntent.data?.getQueryParameter("phone"))
        assertEquals(formattedListingMsg, firstIntent.data?.getQueryParameter("text"))

        // Verify fallback execution does not throw when WhatsApp APK isn't installed in Robolectric
        var errorMsg: String? = null
        openWhatsappForPublication(
            context = context,
            payload = listingPayload,
            noPhoneMsg = "no phone",
            noWhatsappMsg = "no whatsapp",
            onError = { errorMsg = it }
        )
        // Robolectric ShadowContext launches or routes without crashing
        assertTrue(errorMsg == null || errorMsg == "no whatsapp")

        // 2. Verify UI dispatch across Boutique, Apercu, Home, ProfessionalStudy, and PartnerDetail
        val capturedBoutique = mutableListOf<PublicationWhatsappSharePayload>()
        val capturedApercu = mutableListOf<PublicationWhatsappSharePayload>()
        val capturedHome = mutableListOf<PublicationWhatsappSharePayload>()
        val capturedStudy = mutableListOf<PublicationWhatsappSharePayload>()
        val capturedPartner = mutableListOf<PublicationWhatsappSharePayload>()

        val provider = ServiceProvider(
            id = "p_share_1",
            ownerUid = "owner_p",
            nom = "Bamba Ali",
            ville = "Bouaké",
            domaine = "Bâtiment",
            metier = "Plombier",
            experience = "5 ans",
            dispo = "7j/7",
            zone = "Bouaké et environs",
            presentation = "Intervention rapide.",
            opportunite = "Devis gratuit",
            contactPhone = "0544556677",
            ownerPhone = "0544556677",
            showWhatsapp = true,
            photoDataList = listOf(firstPhotoBase64),
            isOnline = true
        )
        val study = ProfessionalStudyProfile(
            id = "s_share_1",
            ownerUid = "owner_s",
            visibility = ModerationVisibility.PUBLIC,
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            fullName = "Koffi Nadia",
            city = "Abidjan",
            phoneWhatsapp = "0102030405",
            ownerPhone = "0102030405",
            showWhatsapp = true,
            studyField = "Informatique",
            institution = "ESATIC",
            educationLevel = "Licence 3",
            specialty = "Développement Mobile",
            skills = "Kotlin, Android",
            experiences = "Stage 6 mois",
            description = "Disponible immédiatement.",
            photoBase64 = firstPhotoBase64,
            cvFileName = "cv_nadia.pdf",
            cvDataBase64 = "JVBERi0xLjQ="
        )
        val partner = PartnerPublicProfile(
            id = "part_share",
            partnerId = "part_share",
            ownerUid = "owner_part",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Ivoire Tech",
            city = "Abidjan",
            publicPhone = "0711223344",
            publicActive = true,
            spaceEnabled = true
        )
        val partnerPub = PartnerPublication(
            id = "pub_share_1",
            partnerId = "part_share",
            ownerUid = "owner_part",
            companyName = "Ivoire Tech",
            categoryTag = "Service IT",
            title = "Maintenance Réseau",
            description = "Audit et câblage complet.",
            hasPrice = true,
            priceText = "120000",
            city = "Marcory",
            contactPhone = "0711223344",
            ownerPhone = "0711223344",
            showWhatsapp = true,
            photoDataList = listOf(firstPhotoBase64),
            extraDetails = mapOf("Garantie" to "12 mois")
        )

        var screenMode by mutableStateOf("BOUTIQUE")
        composeTestRule.setContent {
            RelationMgTheme {
                when (screenMode) {
                    "BOUTIQUE" -> BoutiqueScreen(
                        currentUserId = "viewer",
                        selectedSelectorCategory = BoutiqueCategory.IMMOBILIER,
                        listingsState = StreamUiState.Success(listOf(listing)),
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
                        onOpenWhatsappPublication = { capturedBoutique.add(it) }
                    )
                    "APERCU" -> ApercuScreen(
                        currentUserId = "viewer",
                        providersState = StreamUiState.Success(listOf(provider)),
                        conversations = emptyList(),
                        unreadCount = 0,
                        isSendingMessage = false,
                        onBack = {},
                        onOpenInbox = {},
                        onOpenConversation = {},
                        onToggleOnline = {},
                        onDeleteProvider = {},
                        onSendServiceRequest = { _, _, _ -> },
                        onOpenWhatsappPublication = { capturedApercu.add(it) }
                    )
                    "HOME" -> HomeScreen(
                        uiState = FormUiState(),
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
                        providersState = StreamUiState.Success(listOf(provider)),
                        currentUserId = "viewer",
                        onOpenWhatsappPublication = { capturedHome.add(it) }
                    )
                    "STUDY" -> ProfessionalStudyScreen(
                        studyForm = ProfessionalStudyFormState(),
                        publicStudiesState = StreamUiState.Success(listOf(study)),
                        myStudies = emptyList(),
                        currentUserId = "viewer",
                        onBack = {},
                        onToggleFormExpanded = {},
                        onCollapseForm = {},
                        onFullNameChange = {},
                        onCityChange = {},
                        onPhoneChange = {},
                        onStudyFieldOptionSelect = {},
                        onStudyFieldCustomChange = {},
                        onInstitutionChange = {},
                        onEducationLevelOptionSelect = {},
                        onEducationLevelCustomChange = {},
                        onDiplomaOptionSelect = {},
                        onDiplomaCustomChange = {},
                        onSpecialtyChange = {},
                        onSkillsChange = {},
                        onExperiencesChange = {},
                        onDescriptionChange = {},
                        onPickPhoto = {},
                        onClearPhoto = {},
                        onPickCv = {},
                        onClearCv = {},
                        onSubmitClick = {},
                        onCancelEditRefused = {},
                        onResubmitRefusedStudy = {},
                        onDeleteStudy = {},
                        onDownloadOrOpenCv = {},
                        onOpenWhatsappPublication = { capturedStudy.add(it) }
                    )
                    "PARTNER" -> PartnerDetailScreen(
                        partner = partner,
                        publicationsState = StreamUiState.Success(listOf(partnerPub)),
                        onSelectPartnerForStream = {},
                        onBack = {},
                        onCallPhone = {},
                        onWhatsappPhone = {},
                        onOpenGmailEmail = { _, _ -> },
                        onOpenWebsiteUrl = {},
                        currentUserId = "viewer",
                        onWhatsappPublicationShare = { capturedPartner.add(it) }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_whatsapp_icon_b_share_1").performClick()
        assertEquals(1, capturedBoutique.size)
        assertEquals(firstPhotoBase64, capturedBoutique.first().firstImageBase64)
        assertEquals("Appartement Standing Riviera", capturedBoutique.first().title)

        screenMode = "APERCU"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("provider_whatsapp_icon_p_share_1").performClick()
        assertEquals(1, capturedApercu.size)
        assertEquals(firstPhotoBase64, capturedApercu.first().firstImageBase64)
        assertEquals("Plombier", capturedApercu.first().title)
        assertTrue(capturedApercu.first().details.any { it.first == "Expérience" && it.second == "5 ans" })
        assertTrue(capturedApercu.first().details.any { it.first == "Zone d'intervention" && it.second == "Bouaké et environs" })

        screenMode = "HOME"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_lazy_column").performScrollToKey("home_provider_p_share_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("provider_whatsapp_icon_p_share_1").performScrollTo().performClick()
        assertEquals(1, capturedHome.size)
        assertEquals(firstPhotoBase64, capturedHome.first().firstImageBase64)

        screenMode = "STUDY"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prof_study_lazy_list").performScrollToKey("s_share_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prof_study_whatsapp_button_s_share_1").performScrollTo().performClick()
        assertEquals(1, capturedStudy.size)
        assertEquals(firstPhotoBase64, capturedStudy.first().firstImageBase64)
        assertEquals("Informatique", capturedStudy.first().title)
        assertTrue(capturedStudy.first().details.any { it.first == "Établissement" && it.second == "ESATIC" })

        screenMode = "PARTNER"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_pub_whatsapp_button_pub_share_1").performScrollTo().performClick()
        assertEquals(1, capturedPartner.size)
        assertEquals(firstPhotoBase64, capturedPartner.first().firstImageBase64)
        assertEquals("Maintenance Réseau", capturedPartner.first().title)
        assertTrue(capturedPartner.first().details.any { it.first == "Garantie" && it.second == "12 mois" })
    }
}
