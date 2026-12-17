package com.example.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppUpdateConfig
import com.example.data.AppUpdateManager
import com.example.data.AppUpdateStatus
import com.example.data.AppUpdateUiState
import com.example.ui.theme.RelationMgTheme
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AppUpdateFeatureTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeScreen_noLongerShowsOldQrDownloadOption() {
        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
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
                    onSubmitClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("qr_toggle_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("qr_code_image").assertDoesNotExist()
        composeTestRule.onNodeWithText(
            "SCANNER OU CLIQUER POUR TÉLÉCHARGER L'APPLICATION",
            ignoreCase = true
        ).assertDoesNotExist()
    }

    @Test
    fun profileDrawer_showsUpToDate_whenNoNewerVersionAvailable() {
        var checkClicks = 0
        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Marc", ville = "Abidjan", whatsapp = "0707070707"),
                    userEmail = "marc@gmail.com",
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    appUpdateState = AppUpdateUiState(
                        installedVersionCode = 1L,
                        installedVersionName = "1.0",
                        latestVersionCode = 1L,
                        latestVersionName = "1.0",
                        status = AppUpdateStatus.UP_TO_DATE
                    ),
                    onCheckForUpdateClick = { checkClicks++ },
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_app_update_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("MISE À JOUR DE L'APPLICATION", substring = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_update_up_to_date_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("APPLICATION À JOUR", substring = true)
        composeTestRule.onNodeWithTag("profile_update_available_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("profile_update_refresh_button")
            .performScrollTo()
            .performClick()
        assertEquals(1, checkClicks)
    }

    @Test
    fun profileDrawer_showsGreenAvailableButton_whenNewerVersionPublished_andTriggersOpen() {
        var openedUpdateScreen = 0
        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Marc", ville = "Abidjan", whatsapp = "0707070707"),
                    userEmail = "marc@gmail.com",
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    appUpdateState = AppUpdateUiState(
                        installedVersionCode = 1L,
                        installedVersionName = "1.0",
                        latestVersionCode = 2L,
                        latestVersionName = "1.1",
                        apkDownloadUrl = "https://example.com/relation-mg-1.1.apk",
                        status = AppUpdateStatus.AVAILABLE
                    ),
                    onOpenAppUpdate = { openedUpdateScreen++ },
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_update_available_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("NOUVELLE MISE À JOUR DISPONIBLE", substring = true)
            .performClick()

        assertEquals(1, openedUpdateScreen)
    }

    @Test
    fun appUpdateScreen_downloadingState_showsDownloadingTextAndProgress0To100() {
        composeTestRule.setContent {
            RelationMgTheme {
                AppUpdateScreen(
                    appUpdateState = AppUpdateUiState(
                        installedVersionCode = 1L,
                        installedVersionName = "1.0",
                        latestVersionCode = 2L,
                        latestVersionName = "1.1",
                        apkDownloadUrl = "https://example.com/relation-mg-1.1.apk",
                        status = AppUpdateStatus.DOWNLOADING,
                        downloadProgress = 42,
                        downloadedBytes = 4_200_000L,
                        totalBytes = 10_000_000L
                    ),
                    onBack = {},
                    onRetryDownload = {},
                    onInstallClick = {},
                    onOpenUnknownSourcesSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("app_update_green_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_update_downloading_text")
            .assertIsDisplayed()
            .assertTextContains("TÉLÉCHARGEMENT DE LA MISE À JOUR EN COURS…")
        composeTestRule.onNodeWithTag("app_update_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_update_progress_percent")
            .assertIsDisplayed()
            .assertTextContains("42 %")
    }

    @Test
    fun appUpdateScreen_readyToInstall_showsInstallButton_andTriggersInstall() {
        var installClicks = 0
        composeTestRule.setContent {
            RelationMgTheme {
                AppUpdateScreen(
                    appUpdateState = AppUpdateUiState(
                        installedVersionCode = 1L,
                        installedVersionName = "1.0",
                        latestVersionCode = 2L,
                        latestVersionName = "1.1",
                        apkDownloadUrl = "https://example.com/relation-mg-1.1.apk",
                        status = AppUpdateStatus.READY_TO_INSTALL,
                        downloadProgress = 100
                    ),
                    onBack = {},
                    onRetryDownload = {},
                    onInstallClick = { installClicks++ },
                    onOpenUnknownSourcesSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("app_update_progress_percent")
            .assertIsDisplayed()
            .assertTextContains("100 %")
        composeTestRule.onNodeWithTag("app_update_install_button")
            .assertIsDisplayed()
            .assertTextContains("INSTALLER LA MISE À JOUR", substring = true)
            .performClick()

        assertEquals(1, installClicks)
    }

    @Test
    fun appUpdateScreen_needsUnknownSourcesPermission_showsGuidanceAndSettingsButton() {
        var settingsClicks = 0
        composeTestRule.setContent {
            RelationMgTheme {
                AppUpdateScreen(
                    appUpdateState = AppUpdateUiState(
                        installedVersionCode = 1L,
                        installedVersionName = "1.0",
                        latestVersionCode = 2L,
                        latestVersionName = "1.1",
                        apkDownloadUrl = "https://example.com/relation-mg-1.1.apk",
                        status = AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION,
                        downloadProgress = 100
                    ),
                    onBack = {},
                    onRetryDownload = {},
                    onInstallClick = {},
                    onOpenUnknownSourcesSettings = { settingsClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("app_update_unknown_sources_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_update_open_settings_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, settingsClicks)
    }

    @Test
    fun versionComparison_rejectsEqualOlderAndCleartextUrls() {
        assertTrue(
            AppUpdateConfig(
                latestVersionCode = 2L,
                latestVersionName = "1.1",
                apkDownloadUrl = "https://cdn.example.com/app.apk"
            ).isNewerThan(1L)
        )
        assertFalse(
            AppUpdateConfig(
                latestVersionCode = 1L,
                latestVersionName = "1.0",
                apkDownloadUrl = "https://cdn.example.com/app.apk"
            ).isNewerThan(1L)
        )
        assertFalse(
            AppUpdateConfig(
                latestVersionCode = 3L,
                latestVersionName = "1.2",
                apkDownloadUrl = "http://cdn.example.com/app.apk"
            ).isNewerThan(1L)
        )
        assertFalse(AppUpdateManager.isNewerVersion(5L, 4L, "https://cdn.example.com/app.apk"))
    }

    @Test
    fun downloadApk_streamsProgress0To100_andCreatesValidInstallAndSettingsIntents() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val payload = ByteArray(128 * 1024) { idx ->
            when (idx) {
                0 -> 0x50.toByte() // 'P'
                1 -> 0x4B.toByte() // 'K'
                2 -> 0x03.toByte()
                3 -> 0x04.toByte()
                else -> (idx % 251).toByte()
            }
        }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/update.apk") { exchange ->
            exchange.responseHeaders.add("Content-Type", "application/vnd.android.package-archive")
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { out ->
                out.write(payload)
            }
        }
        server.start()

        val progressEvents = mutableListOf<Int>()
        val targetFile: File = AppUpdateManager.getUpdateApkFile(context)
        if (targetFile.exists()) targetFile.delete()

        try {
            val port = server.address.port
            val result = runBlocking {
                AppUpdateManager.downloadApk(
                    urlString = "http://127.0.0.1:$port/update.apk",
                    targetFile = targetFile,
                    allowCleartextForTests = true
                ) { percent, _, _ ->
                    progressEvents.add(percent)
                }
            }

            assertTrue(result.isSuccess)
            assertTrue(targetFile.exists())
            assertEquals(payload.size.toLong(), targetFile.length())
            assertEquals(0, progressEvents.first())
            assertEquals(100, progressEvents.last())

            val installIntent = AppUpdateManager.createInstallApkIntent(context, targetFile)
            assertEquals(Intent.ACTION_VIEW, installIntent.action)
            assertEquals("application/vnd.android.package-archive", installIntent.type)
            assertEquals("content", installIntent.data?.scheme)
            assertEquals("${context.packageName}.fileprovider", installIntent.data?.authority)
            assertTrue((installIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)

            val settingsIntent = AppUpdateManager.createUnknownSourcesSettingsIntent(context)
            assertEquals(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, settingsIntent.action)
            assertEquals("package:${context.packageName}", settingsIntent.dataString)
        } finally {
            server.stop(0)
            if (targetFile.exists()) targetFile.delete()
        }
    }
}
