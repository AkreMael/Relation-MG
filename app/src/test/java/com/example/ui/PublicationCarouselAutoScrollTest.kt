package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.ServiceProvider
import com.example.ui.components.PUBLICATION_CAROUSEL_AUTO_ADVANCE_MS
import com.example.ui.components.ProviderPresentationCard
import com.example.ui.components.PublicationDetailPhotoCarousel
import com.example.ui.components.publicationCarouselSlideIndex
import com.example.ui.theme.RelationMgTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

class PublicationCarouselLogicTest {

    @Test
    fun autoAdvanceIntervalIsThreeSeconds() {
        assertEquals(3_000L, PUBLICATION_CAROUSEL_AUTO_ADVANCE_MS)
    }

    @Test
    fun circularSlideIndexMapsForwardAndBackwardSafely() {
        assertEquals(0, publicationCarouselSlideIndex(0, 1))
        assertEquals(0, publicationCarouselSlideIndex(5, 1))
        assertEquals(0, publicationCarouselSlideIndex(6000, 3))
        assertEquals(1, publicationCarouselSlideIndex(6001, 3))
        assertEquals(2, publicationCarouselSlideIndex(6002, 3))
        assertEquals(0, publicationCarouselSlideIndex(6003, 3))
        assertEquals(2, publicationCarouselSlideIndex(5999, 3))
        assertEquals(1, publicationCarouselSlideIndex(-1, 2))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class PublicationCarouselAutoScrollTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Bitmap(colorInt: Int): String {
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(colorInt)
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun singleImageDisablesCarouselPagerInCardsAndDetails() {
        val photo = sampleBase64Bitmap(0xFF1E88E5.toInt())
        val singleProvider = ServiceProvider(
            id = "prov_single",
            ownerUid = "u1",
            nom = "Awa Koné",
            ville = "Abidjan",
            domaine = "Coiffure",
            metier = "Coiffeuse",
            photoDataList = listOf(photo),
            isOnline = true
        )
        val singleListing = BoutiqueListing(
            id = "bout_single",
            ownerUid = "u2",
            category = BoutiqueCategory.VENTE.firestoreValue,
            title = "Sac cuir",
            priceText = "15000",
            photoDataList = listOf(photo)
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ProviderPresentationCard(
                    provider = singleProvider,
                    isMine = false,
                    onOpenPhotoPreview = { _, _ -> },
                    onRequestDelete = {},
                    onShowDetails = {},
                    onChatClick = {},
                    onToggleOnline = {}
                )
                BoutiqueScreen(
                    currentUserId = "viewer",
                    selectedSelectorCategory = null,
                    listingsState = StreamUiState.Success(listOf(singleListing)),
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
                    onOpenWhatsapp = {}
                )
                PublicationDetailPhotoCarousel(
                    photos = listOf(photo),
                    contentDescription = "Détail",
                    categoryBadgeLabel = "Vente",
                    onOpenPhotoPreview = { _, _ -> },
                    photoTestTagPrefix = "detail_single"
                )
            }
        }

        composeTestRule.onNodeWithTag("provider_photo_prov_single_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_photo_pager_prov_single").assertDoesNotExist()
        composeTestRule.onNodeWithTag("boutique_photo_bout_single_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_photo_pager_bout_single").assertDoesNotExist()
        composeTestRule.onNodeWithTag("detail_single_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_single_pager").assertDoesNotExist()
    }

    @Test
    fun multiImageDetailCarouselAutoAdvancesEveryThreeSecondsAndSupportsBidirectionalSwipe() {
        val photos = listOf(
            sampleBase64Bitmap(0xFFE53935.toInt()),
            sampleBase64Bitmap(0xFF43A047.toInt()),
            sampleBase64Bitmap(0xFF1E88E5.toInt())
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PublicationDetailPhotoCarousel(
                    photos = photos,
                    contentDescription = "Produit multi-photos",
                    categoryBadgeLabel = "Hôtel",
                    onOpenPhotoPreview = { _, _ -> },
                    photoTestTagPrefix = "detail_multi"
                )
            }
        }

        composeTestRule.onNodeWithTag("detail_multi_pager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_multi_0").assertIsDisplayed()

        // After 3 seconds + transition, advances automatically to image 1
        composeTestRule.mainClock.advanceTimeBy(3_600L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_multi_1").assertIsDisplayed()

        // Manual swipe left advances to image 2; manual swipe right returns to image 1
        composeTestRule.onNodeWithTag("detail_multi_pager").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_multi_2").assertIsDisplayed()

        composeTestRule.onNodeWithTag("detail_multi_pager").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_multi_1").assertIsDisplayed()
    }
}
