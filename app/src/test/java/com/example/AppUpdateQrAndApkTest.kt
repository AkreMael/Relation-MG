package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.AppUpdateStatus
import com.example.data.AppUpdateStorageMode
import com.example.data.AppUpdateUiState
import com.example.ui.FormUiState
import com.example.ui.RelationProfileDrawerContent
import com.example.ui.theme.RelationMgTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateQrAndApkTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `profile drawer QR icon opens centered dialog with framed QR code and clickable INSTALLER text`() {
        var installTriggered = false
        val updateState = AppUpdateUiState(
            installedVersionCode = 1L,
            installedVersionName = "1.0",
            latestVersionCode = 2L,
            latestVersionName = "1.2.0",
            apkDownloadUrl = "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0547617253.firebasestorage.app/o/app_releases%2Fapk_2_170000%2Frelation_mg_v1.2.apk?alt=media&token=abc",
            apkStorageMode = AppUpdateStorageMode.FIREBASE_STORAGE,
            apkStoragePath = "app_releases/apk_2_170000/relation_mg_v1.2.apk",
            apkReleaseId = "apk_2_170000",
            apkFileName = "relation_mg_v1.2.apk",
            status = AppUpdateStatus.UP_TO_DATE
        )

        composeRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Kouassi Jean", ville = "Abidjan", whatsapp = "+2250700000000"),
                    userEmail = "user@example.com",
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    appUpdateState = updateState,
                    onQrInstallClick = { installTriggered = true },
                    onSignOutClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("profile_update_qr_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag("app_update_qr_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_qr_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_qr_image").assertIsDisplayed()
        composeRule.onNodeWithText("INSTALLER").assertIsDisplayed()
        composeRule.onNodeWithTag("app_update_qr_install_text")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        assertTrue(installTriggered)
    }
}
