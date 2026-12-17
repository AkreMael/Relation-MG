package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.ServiceProvider
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ApercuPhotoPreviewTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Bitmap(color: Int): String {
        val bitmap = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        bitmap.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun clickingMultiPhotoCardOpensForegroundPreviewPagerAndKeepsCardPhotoIntact() {
        val photo1 = sampleBase64Bitmap(0xFF008F4C.toInt())
        val photo2 = sampleBase64Bitmap(0xFFFF9800.toInt())
        val multiProvider = ServiceProvider(
            id = "p1",
            ownerUid = "other_user",
            nom = "Kouassi Marc",
            ville = "Abidjan",
            domaine = "Bâtiment",
            metier = "Électricien",
            photoDataList = listOf(photo1, photo2),
            isOnline = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "me",
                    providersState = StreamUiState.Success(listOf(multiProvider)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onSendServiceRequest = { _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("provider_photo_p1_0").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("photo_preview_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_preview_pager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("enlarged_photo_p1_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_preview_close_button").assertIsDisplayed()
        // Original photo in publication card remains in place (not moved or hidden)
        composeTestRule.onNodeWithTag("provider_photo_p1_0").assertExists()

        composeTestRule.onNodeWithTag("photo_preview_close_button").performClick()
        composeTestRule.onNodeWithTag("photo_preview_window").assertDoesNotExist()
        composeTestRule.onNodeWithTag("provider_photo_p1_0").assertIsDisplayed()
    }

    @Test
    fun clickingSinglePhotoCardOpensNonScrollablePreviewWindow() {
        val singlePhoto = sampleBase64Bitmap(0xFF1E88E5.toInt())
        val singleProvider = ServiceProvider(
            id = "p2",
            ownerUid = "other_user_2",
            nom = "Awa Traoré",
            ville = "Bouaké",
            domaine = "Beauté",
            metier = "Coiffeuse",
            photoDataList = listOf(singlePhoto),
            isOnline = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "me",
                    providersState = StreamUiState.Success(listOf(singleProvider)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onSendServiceRequest = { _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("provider_photo_p2_0").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("photo_preview_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("enlarged_photo_p2_0").assertIsDisplayed()
        // Single photo must NOT instantiate a horizontal scroll pager
        composeTestRule.onNodeWithTag("photo_preview_pager").assertDoesNotExist()

        composeTestRule.onNodeWithTag("photo_preview_close_button").performClick()
        composeTestRule.onNodeWithTag("photo_preview_window").assertDoesNotExist()
    }

    @Test
    fun clickingPhotoInsideProfileDetailSheetOpensForegroundPreviewWindow() {
        val photo1 = sampleBase64Bitmap(0xFF43A047.toInt())
        val photo2 = sampleBase64Bitmap(0xFFE53935.toInt())
        val provider = ServiceProvider(
            id = "p3",
            ownerUid = "other_user_3",
            nom = "Yao Jean",
            ville = "Yamoussoukro",
            domaine = "Mécanique",
            metier = "Mécanicien auto",
            photoDataList = listOf(photo1, photo2),
            isOnline = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "me",
                    providersState = StreamUiState.Success(listOf(provider)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onSendServiceRequest = { _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("show_details_button_p3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_photo_p3_0").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("photo_preview_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_preview_pager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("photo_preview_close_button").performClick()

        composeTestRule.onNodeWithTag("photo_preview_window").assertDoesNotExist()
        composeTestRule.onNodeWithTag("detail_photo_p3_0").assertIsDisplayed()
    }
}
