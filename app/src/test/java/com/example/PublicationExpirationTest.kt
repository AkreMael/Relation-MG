package com.example

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.ModerationStatus
import com.example.data.PartnerPublication
import com.example.data.ProfessionalStudyProfile
import com.example.data.ServiceProvider
import com.example.data.computeOneMonthExpirationDate
import com.example.data.isExpired
import com.example.data.isPublicationExpired
import com.example.ui.BoutiqueScreen
import com.example.ui.StreamUiState
import com.example.ui.components.ExpiredPublicationDeleteConfirmationDialog
import com.example.ui.components.PublicationExpiredOwnerOverlay
import com.example.ui.components.PublicationExpiredPublicOverlay
import com.example.ui.theme.RelationMgTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Date

class PublicationExpirationLogicTest {

    @Test
    fun oneMonthExpirationPreservesExactDayAndTimeOneMonthLater() {
        val startCal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 15, 14, 37, 22)
            set(Calendar.MILLISECOND, 125)
        }
        val expectedCal = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 15, 14, 37, 22)
            set(Calendar.MILLISECOND, 125)
        }
        val computed = computeOneMonthExpirationDate(startCal.time)
        assertEquals(expectedCal.timeInMillis, computed.time)
    }

    @Test
    fun oneMonthExpirationClampsMonthEndSafely() {
        val jan31 = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 31, 9, 15, 45)
            set(Calendar.MILLISECOND, 0)
        }
        val expectedFeb28 = Calendar.getInstance().apply {
            set(2026, Calendar.FEBRUARY, 28, 9, 15, 45)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals(expectedFeb28.timeInMillis, computeOneMonthExpirationDate(jan31.time).time)
    }

    @Test
    fun expirationTriggersAtExactTimestampAndIgnoresNonPublicItems() {
        val publishedMs = 1_700_000_000_000L
        val publishedTs = Timestamp(Date(publishedMs))
        val expiresDate = computeOneMonthExpirationDate(Date(publishedMs))
        val expiresTs = Timestamp(expiresDate)

        // One millisecond before expiration -> NOT expired
        assertFalse(
            isPublicationExpired(
                visibility = "public",
                moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                expiresAt = expiresTs,
                publishedAt = publishedTs,
                createdAt = publishedTs,
                updatedAt = publishedTs,
                nowMillis = expiresDate.time - 1L
            )
        )

        // Exact expiration instant -> EXPIRED
        assertTrue(
            isPublicationExpired(
                visibility = "public",
                moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                expiresAt = expiresTs,
                publishedAt = publishedTs,
                createdAt = publishedTs,
                updatedAt = publishedTs,
                nowMillis = expiresDate.time
            )
        )

        // Fallback when expiresAt is null (uses publishedAt + 1 month)
        assertTrue(
            isPublicationExpired(
                visibility = "public",
                moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                expiresAt = null,
                publishedAt = publishedTs,
                createdAt = null,
                updatedAt = null,
                nowMillis = expiresDate.time
            )
        )

        // Pending or rejected publications never show expired overlay
        assertFalse(
            isPublicationExpired(
                visibility = "pending_validation",
                moderationStatus = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                expiresAt = expiresTs,
                publishedAt = publishedTs,
                createdAt = publishedTs,
                updatedAt = publishedTs,
                nowMillis = expiresDate.time + 10_000L
            )
        )
        assertFalse(
            isPublicationExpired(
                visibility = "rejected",
                moderationStatus = ModerationStatus.REFUSEE.firestoreValue,
                expiresAt = expiresTs,
                publishedAt = publishedTs,
                createdAt = publishedTs,
                updatedAt = publishedTs,
                nowMillis = expiresDate.time + 10_000L
            )
        )
    }

    @Test
    fun allFourPublicationModelsRespectIsExpiredExtension() {
        val pastExpiredTs = Timestamp(Date(1_600_000_000_000L))
        val futureExpiredTs = Timestamp(Date(4_000_000_000_000L))
        val nowMs = 1_800_000_000_000L

        val providerExpired = ServiceProvider(
            id = "p1",
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            expiresAt = pastExpiredTs
        )
        val listingExpired = BoutiqueListing(
            id = "b1",
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            expiresAt = pastExpiredTs
        )
        val studyExpired = ProfessionalStudyProfile(
            id = "s1",
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            expiresAt = pastExpiredTs
        )
        val partnerPubExpired = PartnerPublication(
            id = "pp1",
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            expiresAt = pastExpiredTs
        )

        assertTrue(providerExpired.isExpired(nowMs))
        assertTrue(listingExpired.isExpired(nowMs))
        assertTrue(studyExpired.isExpired(nowMs))
        assertTrue(partnerPubExpired.isExpired(nowMs))

        assertFalse(providerExpired.copy(expiresAt = futureExpiredTs).isExpired(nowMs))
        assertFalse(listingExpired.copy(expiresAt = futureExpiredTs).isExpired(nowMs))
        assertFalse(studyExpired.copy(expiresAt = futureExpiredTs).isExpired(nowMs))
        assertFalse(partnerPubExpired.copy(expiresAt = futureExpiredTs).isExpired(nowMs))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class PublicationExpirationUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun ownerExpiredOverlayBlocksUnderlyingCardAndTriggersReactivateAndRetire() {
        var underlyingClicks = 0
        var reactivateClicks = 0
        var retireClicks = 0

        composeTestRule.setContent {
            RelationMgTheme {
                PublicationExpiredOwnerOverlay(
                    onReactivate = { reactivateClicks++ },
                    onRetire = { retireClicks++ },
                    cornerShape = RoundedCornerShape(18.dp),
                    tagSuffix = "owner_test"
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clickable { underlyingClicks++ }
                            .testTag("underlying_owner_card")
                    ) {
                        Text("Original Card")
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("expired_owner_overlay_owner_test").assertIsDisplayed()
        composeTestRule.onNodeWithText("Publication expirée").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expired_owner_reactivate_btn_owner_test").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expired_owner_retire_btn_owner_test").assertIsDisplayed()

        // Tapping the scrim edge must NOT propagate to the underlying card or buttons
        composeTestRule.onNodeWithTag("expired_owner_overlay_owner_test")
            .performTouchInput { click(Offset(10f, 10f)) }
        composeTestRule.waitForIdle()
        assertEquals(0, underlyingClicks)
        assertEquals(0, reactivateClicks)
        assertEquals(0, retireClicks)

        // Tapping Réactiver and Retirer triggers their exact callbacks without leaking underneath
        composeTestRule.onNodeWithTag("expired_owner_reactivate_btn_owner_test").performClick()
        composeTestRule.onNodeWithTag("expired_owner_retire_btn_owner_test").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, reactivateClicks)
        assertEquals(1, retireClicks)
        assertEquals(0, underlyingClicks)
    }

    @Test
    fun publicExpiredOverlayDisplaysOfflineLabelAndIsCompletelyNonClickable() {
        var underlyingClicks = 0

        composeTestRule.setContent {
            RelationMgTheme {
                PublicationExpiredPublicOverlay(
                    cornerShape = RoundedCornerShape(18.dp),
                    tagSuffix = "public_test"
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clickable { underlyingClicks++ }
                            .testTag("underlying_public_card")
                    ) {
                        Text("Public Card")
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("expired_public_overlay_public_test").assertIsDisplayed()
        composeTestRule.onNodeWithText("PUBLICATION HORS LIGNE").assertIsDisplayed()
        composeTestRule.onNodeWithText("Réactiver").assertDoesNotExist()
        composeTestRule.onNodeWithText("Retirer").assertDoesNotExist()

        composeTestRule.onNodeWithTag("expired_public_overlay_public_test").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, underlyingClicks)
    }

    @Test
    fun deleteConfirmationDialogDisplaysExactTextAndFiresCallbacks() {
        var confirmed = 0
        var dismissed = 0

        composeTestRule.setContent {
            RelationMgTheme {
                ExpiredPublicationDeleteConfirmationDialog(
                    onConfirmDelete = { confirmed++ },
                    onDismiss = { dismissed++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("expired_delete_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Voulez-vous supprimer définitivement cette publication ?")
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("expired_delete_confirm_btn").performClick()
        composeTestRule.onNodeWithTag("expired_delete_cancel_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, confirmed)
        assertEquals(1, dismissed)
    }

    @Test
    fun boutiqueScreenShowsOwnerExpiredOverlayInMySpaceAndOfflineOverlayForOtherUsers() {
        val pastTs = Timestamp(Date(1_600_000_000_000L))
        val myExpiredListing = BoutiqueListing(
            id = "mine_exp_1",
            ownerUid = "owner_1",
            category = BoutiqueCategory.LOCATION.firestoreValue,
            title = "Location véhicules 80.000 FCFA",
            priceText = "80 000 FCFA",
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            publishedAt = pastTs,
            expiresAt = pastTs
        )
        val otherExpiredListing = BoutiqueListing(
            id = "other_exp_2",
            ownerUid = "owner_2",
            category = BoutiqueCategory.RESIDENCE.firestoreValue,
            title = "Résidence Cocody",
            priceText = "45 000 FCFA",
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            publishedAt = pastTs,
            expiresAt = pastTs
        )

        var reactivatedId = ""
        var deletedId = ""

        composeTestRule.setContent {
            RelationMgTheme {
                var currentListings by remember {
                    androidx.compose.runtime.mutableStateOf(listOf(myExpiredListing))
                }
                BoutiqueScreen(
                    currentUserId = "owner_1",
                    selectedSelectorCategory = null,
                    listingsState = StreamUiState.Success(listOf(otherExpiredListing)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSelectorCategoryChange = {},
                    onProceedToForm = {},
                    onDeleteListing = { listing ->
                        deletedId = listing.id
                        currentListings = currentListings.filterNot { it.id == listing.id }
                    },
                    onSendMessageToOwner = { _, _, _ -> },
                    onCallOwner = {},
                    onOpenWhatsapp = {},
                    myListings = currentListings,
                    onResubmitRefusedListing = { listing ->
                        reactivatedId = listing.id
                    }
                )
            }
        }

        // Owner sees "Publication expirée" + Réactiver + Retirer on own expired listing
        composeTestRule.onNodeWithTag("expired_owner_overlay_boutique_mine_mine_exp_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expired_owner_reactivate_btn_boutique_mine_mine_exp_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals("mine_exp_1", reactivatedId)

        // Clicking Retirer opens exact French confirmation dialog; confirming deletes item
        composeTestRule.onNodeWithTag("expired_owner_retire_btn_boutique_mine_mine_exp_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Voulez-vous supprimer définitivement cette publication ?")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("expired_delete_confirm_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("mine_exp_1", deletedId)
        composeTestRule.onNodeWithTag("expired_owner_overlay_boutique_mine_mine_exp_1").assertDoesNotExist()

        // Visitor sees "PUBLICATION HORS LIGNE" on expired public card and tapping it does NOT open detail sheet
        composeTestRule.onNodeWithTag("expired_public_overlay_boutique_pub_other_exp_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expired_public_overlay_boutique_pub_other_exp_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("boutique_detail_sheet").assertDoesNotExist()
    }
}
