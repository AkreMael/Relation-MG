package com.example.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.BoutiqueCategory
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.ServiceProvider
import com.example.data.formatAmountWithCfa
import com.example.ui.components.AssociatedPartnerRow
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class PartnerBadgeAndCfaAmountTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Bitmap(color: Int = AndroidColor.MAGENTA): String {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        bitmap.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun samplePartner(id: String = "p1", name: String = "Agence Horizon"): PartnerPublicProfile =
        PartnerPublicProfile(
            id = id,
            partnerId = id,
            ownerUid = "owner_$id",
            activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
            companyName = name,
            city = "Abidjan",
            logoBase64 = sampleBase64Bitmap(),
            publicActive = true,
            spaceEnabled = true
        )

    @Test
    fun formatAmountWithCfa_appendsCfaOnlyWhenAbsent() {
        assertEquals("1500 CFA", formatAmountWithCfa("1500"))
        assertEquals("25 000 CFA", formatAmountWithCfa("  25 000 "))
        assertEquals("1500 CFA", formatAmountWithCfa("1500 CFA"))
        assertEquals("15 000 F CFA", formatAmountWithCfa("15 000 F CFA"))
        assertEquals("20 000 FCFA", formatAmountWithCfa("20 000 FCFA"))
        assertEquals("", formatAmountWithCfa(""))
        assertEquals("", formatAmountWithCfa("   "))
    }

    @Test
    fun boutiqueFormScreen_priceFieldsShowCfaAutomaticallyAcrossCategories() {
        val categories = listOf(
            BoutiqueCategory.LOCATION,
            BoutiqueCategory.VENTE,
            BoutiqueCategory.IMMOBILIER,
            BoutiqueCategory.RESTAURANT
        )
        var currentCategory by mutableStateOf(categories.first())
        var priceText by mutableStateOf("")

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = currentCategory,
                        priceText = priceText
                    ),
                    accountPhoneNumber = "0700112233",
                    onBack = {},
                    onTitleChange = {},
                    onPriceChange = { priceText = it },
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
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_input_price")
            .performScrollTo()
            .performTextInput("1500")
        composeTestRule.waitForIdle()

        categories.forEach { cat ->
            currentCategory = cat
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("boutique_input_price")
                .performScrollTo()
                .assertTextContains("1500 CFA", substring = false)
        }
    }

    @Test
    fun boutiqueFormScreen_residenceAndHotelStayFormulasShowCfaAutomatically() {
        var cat by mutableStateOf(BoutiqueCategory.RESIDENCE)
        var passagePrice by mutableStateOf("")
        var journeePrice by mutableStateOf("")

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = cat,
                        hasPassage = true,
                        passagePrice = passagePrice,
                        hasJournee = true,
                        journeePrice = journeePrice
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
                    onPassagePriceChange = { passagePrice = it },
                    onJourneePriceChange = { journeePrice = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boutique_input_passage_price")
            .performScrollTo()
            .performTextInput("10000")
        composeTestRule.onNodeWithTag("boutique_input_journee_price")
            .performScrollTo()
            .performTextInput("25000")
        composeTestRule.waitForIdle()

        listOf(BoutiqueCategory.RESIDENCE, BoutiqueCategory.HOTEL).forEach { stayCat ->
            cat = stayCat
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("boutique_input_passage_price")
                .performScrollTo()
                .assertTextContains("10000 CFA", substring = false)
            composeTestRule.onNodeWithTag("boutique_input_journee_price")
                .performScrollTo()
                .assertTextContains("25000 CFA", substring = false)
        }
    }

    @Test
    fun partnerSpaceScreen_showsCfaOnInputAndOmitsSansPrixInMesPosts() {
        val partner = samplePartner("p1", "Immo Horizon")
        val space = PartnerSpace(
            id = "p1",
            partnerId = "p1",
            ownerUid = "owner_p1",
            companyName = "Immo Horizon",
            spaceEnabled = true
        )
        var state by mutableStateOf(PartnershipUiState(pubHasPrice = true, pubPriceText = ""))
        val pricedPub = PartnerPublication(
            id = "pub_priced",
            partnerId = "p1",
            ownerUid = "owner_p1",
            companyName = "Immo Horizon",
            title = "Villa avec prix",
            description = "Description avec prix",
            hasPrice = true,
            priceText = "1500",
            moderationStatus = "acceptee",
            visibility = "public"
        )
        val unpricedPub = PartnerPublication(
            id = "pub_empty",
            partnerId = "p1",
            ownerUid = "owner_p1",
            companyName = "Immo Horizon",
            title = "Terrain sans montant",
            description = "Description sans montant",
            hasPrice = false,
            priceText = "",
            moderationStatus = "acceptee",
            visibility = "public"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerSpaceScreen(
                    partner = partner,
                    partnerSpace = space,
                    uiState = state,
                    myPublications = listOf(pricedPub, unpricedPub),
                    myPayments = emptyList(),
                    onBack = {},
                    onCategoryChange = {},
                    onTitleChange = {},
                    onDescriptionChange = {},
                    onHasPriceChange = { state = state.copy(pubHasPrice = it) },
                    onPriceChange = { state = state.copy(pubPriceText = it) },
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

        composeTestRule.onNodeWithTag("partner_space_price_input")
            .performScrollTo()
            .performTextInput("1500")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_space_price_input")
            .assertTextContains("1500 CFA", substring = false)

        composeTestRule.onNodeWithText("Mes posts", substring = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_space_post_price_pub_priced")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("1500 CFA")
        composeTestRule.onNodeWithTag("partner_space_post_price_pub_empty").assertDoesNotExist()
        composeTestRule.onNodeWithText("Sans prix", ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun partnerDetailScreen_showsCfaForPricedPublicationAndNothingForUnpriced() {
        val partner = samplePartner("p1", "Agence Étoile")
        val pricedPub = PartnerPublication(
            id = "pub_1",
            partnerId = "p1",
            ownerUid = "owner_p1",
            companyName = "Agence Étoile",
            categoryTag = "Promo",
            title = "Pack Déco",
            description = "Offre spéciale avec montant.",
            hasPrice = true,
            priceText = "1500",
            moderationStatus = "acceptee",
            visibility = "public"
        )
        val noPricePub = PartnerPublication(
            id = "pub_2",
            partnerId = "p1",
            ownerUid = "owner_p1",
            companyName = "Agence Étoile",
            categoryTag = "Service",
            title = "Conseil Architecte",
            description = "Offre sans montant indiqué.",
            hasPrice = false,
            priceText = "",
            moderationStatus = "acceptee",
            visibility = "public"
        )
        val blankPriceFlagTruePub = PartnerPublication(
            id = "pub_3",
            partnerId = "p1",
            ownerUid = "owner_p1",
            companyName = "Agence Étoile",
            categoryTag = "",
            title = "Visite Gratuite",
            description = "Montant non renseigné.",
            hasPrice = true,
            priceText = "   ",
            moderationStatus = "acceptee",
            visibility = "public"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerDetailScreen(
                    partner = partner,
                    publicationsState = StreamUiState.Success(listOf(pricedPub, noPricePub, blankPriceFlagTruePub)),
                    onSelectPartnerForStream = {},
                    onBack = {},
                    onCallPhone = {},
                    onWhatsappPhone = {},
                    onOpenGmailEmail = { _, _ -> },
                    onOpenWebsiteUrl = {},
                    publicPartners = listOf(partner),
                    onOpenPartner = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_pub_price_badge_pub_1")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("1500 CFA")

        composeTestRule.onNodeWithTag("partner_pub_price_badge_pub_2").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_pub_price_badge_pub_3").assertDoesNotExist()
        composeTestRule.onNodeWithText("Sans prix", ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("SANS PRIX", ignoreCase = false).assertDoesNotExist()
    }

    @Test
    fun associatedPartnerRow_rendersInCompactHeight() {
        val partner = samplePartner("p_compact", "Partenaire Compact")
        composeTestRule.setContent {
            RelationMgTheme {
                AssociatedPartnerRow(
                    partnerId = partner.partnerId,
                    partnerName = partner.companyName,
                    partnerLogoBase64 = partner.logoBase64,
                    publicPartners = listOf(partner),
                    onOpenPartner = {},
                    compact = true,
                    testTagPrefix = "test_compact"
                )
            }
        }
        composeTestRule.waitForIdle()

        val bounds = composeTestRule.onNodeWithTag("test_compact_associated_partner_row")
            .assertIsDisplayed()
            .getBoundsInRoot()
        val heightDp = bounds.bottom - bounds.top
        assertTrue("Expected compact AssociatedPartnerRow height < 48.dp, was $heightDp", heightDp < 48.dp)
        val logoBounds = composeTestRule.onNodeWithTag("test_compact_partner_logo", useUnmergedTree = true)
            .assertIsDisplayed()
            .getBoundsInRoot()
        val logoHeightDp = logoBounds.bottom - logoBounds.top
        assertTrue("Expected compact partner logo box height <= 24.dp, was $logoHeightDp", logoHeightDp <= 24.dp)
        composeTestRule.onNodeWithTag("test_compact_partner_name", useUnmergedTree = true).assertIsDisplayed()
    }
}
