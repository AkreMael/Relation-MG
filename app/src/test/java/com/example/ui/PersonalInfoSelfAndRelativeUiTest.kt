package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.ImageCompressionHelper
import com.example.data.ModerationStatus
import com.example.data.PublicationWhatsappSharePayload
import com.example.data.ServiceProvider
import com.example.data.WorkerProviderTargetType
import com.example.data.WorkerSelfRegistration
import com.example.data.buildWhatsappDirectViewIntents
import com.example.data.formatPublicationWhatsappShareMessage
import com.example.data.normalizeWhatsappInternationalDigits
import com.example.data.toWhatsappSharePayload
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
class PersonalInfoSelfAndRelativeUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun selfMode_opensPopup_prefillsAndLocksAccountPersonalFields() {
        var uiState by mutableStateOf(
            FormUiState(
                nom = "Konan Serge",
                ville = "Yamoussoukro",
                whatsapp = "+2250701020304"
            )
        )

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
                    onNomChange = { uiState = uiState.copy(nom = it) },
                    onVilleChange = { uiState = uiState.copy(ville = it) },
                    onWhatsappChange = { uiState = uiState.copy(whatsapp = it) },
                    onWorkerRelativeNomChange = { uiState = uiState.copy(workerRelativeNom = it) },
                    onWorkerRelativeVilleChange = { uiState = uiState.copy(workerRelativeVille = it) },
                    onWorkerRelativeWhatsappChange = { uiState = uiState.copy(workerRelativeWhatsapp = it) },
                    onOpenSelfWorkerForm = {
                        uiState = uiState.copy(
                            workerListingTarget = WorkerListingTarget.SELF,
                            isWorkerFormPopupOpen = true
                        )
                    },
                    onOpenRelativeWorkerForm = {
                        uiState = uiState.copy(
                            workerListingTarget = WorkerListingTarget.RELATIVE,
                            isWorkerFormPopupOpen = true
                        )
                    },
                    onCloseWorkerFormPopup = {
                        uiState = uiState.copy(isWorkerFormPopupOpen = false)
                    },
                    onDomaineSelect = { uiState = uiState.copy(domaine = it) },
                    onMetierChange = { uiState = uiState.copy(metier = it) },
                    onExperienceSelect = { uiState = uiState.copy(experience = it) },
                    onDispoSelect = { uiState = uiState.copy(dispo = it) },
                    onZoneSelect = { zone, _ -> uiState = uiState.copy(zone = zone) },
                    onZoneAutreChange = { uiState = uiState.copy(zoneAutre = it) },
                    onPresentationChange = { uiState = uiState.copy(presentation = it) },
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onOpportuniteChange = { uiState = uiState.copy(opportunite = it) },
                    onSubmitClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_form_toggle_header"))
        composeTestRule.onNodeWithTag("home_form_toggle_header").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("choice_self_online_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("ME METTRE EN LIGNE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("choice_relative_online_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("METTRE UN PROCHE EN LIGNE").assertIsDisplayed()

        composeTestRule.onNodeWithTag("choice_self_online_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_self_locked_notice").assertIsDisplayed()

        composeTestRule.onNodeWithTag("input_nom")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("Konan Serge")
        composeTestRule.onNodeWithTag("input_ville")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("Yamoussoukro")
        composeTestRule.onNodeWithTag("input_whatsapp")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("+2250701020304")
    }

    @Test
    fun relativeMode_opensPopup_hasEditableFieldsWithoutMutatingAccount_andCanRepeat() {
        var uiState by mutableStateOf(
            FormUiState(
                nom = "Traoré Aminata",
                ville = "Abidjan",
                whatsapp = "+2250500112233"
            )
        )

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
                    onNomChange = { uiState = uiState.copy(nom = it) },
                    onVilleChange = { uiState = uiState.copy(ville = it) },
                    onWhatsappChange = { uiState = uiState.copy(whatsapp = it) },
                    onWorkerRelativeNomChange = { uiState = uiState.copy(workerRelativeNom = it) },
                    onWorkerRelativeVilleChange = { uiState = uiState.copy(workerRelativeVille = it) },
                    onWorkerRelativeWhatsappChange = { uiState = uiState.copy(workerRelativeWhatsapp = it) },
                    onOpenSelfWorkerForm = {},
                    onOpenRelativeWorkerForm = {
                        uiState = uiState.copy(
                            workerListingTarget = WorkerListingTarget.RELATIVE,
                            isWorkerFormPopupOpen = true
                        )
                    },
                    onCloseWorkerFormPopup = {
                        uiState = uiState.copy(
                            isWorkerFormPopupOpen = false,
                            workerRelativeNom = "",
                            workerRelativeVille = "",
                            workerRelativeWhatsapp = ""
                        )
                    },
                    onDomaineSelect = { uiState = uiState.copy(domaine = it) },
                    onMetierChange = { uiState = uiState.copy(metier = it) },
                    onExperienceSelect = { uiState = uiState.copy(experience = it) },
                    onDispoSelect = { uiState = uiState.copy(dispo = it) },
                    onZoneSelect = { zone, _ -> uiState = uiState.copy(zone = zone) },
                    onZoneAutreChange = { uiState = uiState.copy(zoneAutre = it) },
                    onPresentationChange = { uiState = uiState.copy(presentation = it) },
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onOpportuniteChange = { uiState = uiState.copy(opportunite = it) },
                    onSubmitClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_form_toggle_header"))
        composeTestRule.onNodeWithTag("home_form_toggle_header").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("choice_relative_online_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_relative_notice").assertIsDisplayed()

        composeTestRule.onNodeWithTag("input_nom")
            .performScrollTo()
            .assertIsEnabled()
            .performTextInput("Coulibaly Karim")
        composeTestRule.onNodeWithTag("input_ville")
            .performScrollTo()
            .assertIsEnabled()
            .performTextInput("Korhogo")
        composeTestRule.onNodeWithTag("input_whatsapp")
            .performScrollTo()
            .assertIsEnabled()
            .performTextInput("+2250144556677")
        composeTestRule.waitForIdle()

        // Relative inputs updated without altering account fields
        assertEquals("Coulibaly Karim", uiState.workerRelativeNom)
        assertEquals("Korhogo", uiState.workerRelativeVille)
        assertEquals("+2250144556677", uiState.workerRelativeWhatsapp)
        assertEquals("Traoré Aminata", uiState.nom)
        assertEquals("Abidjan", uiState.ville)
        assertEquals("+2250500112233", uiState.whatsapp)

        // Close and reopen for a 2nd relative
        composeTestRule.onNodeWithTag("home_worker_popup_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertDoesNotExist()

        composeTestRule.onNodeWithTag("choice_relative_online_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_nom")
            .performScrollTo()
            .assertIsEnabled()
            .performTextInput("N'Guessan Aya")
        composeTestRule.waitForIdle()
        assertEquals("N'Guessan Aya", uiState.workerRelativeNom)
        assertEquals("Traoré Aminata", uiState.nom)
    }

    @Test
    fun selfAlreadyOnline_showsGreenCheckBadge_opensAlreadyOnlineDialog_keepsRelativeEnabled() {
        var selfClickCount = 0
        val selfProvider = com.example.data.ServiceProvider(
            id = "prov_self_1",
            ownerUid = "u_self_1",
            targetType = "SELF",
            visibility = "public",
            nom = "Diabaté Moussa",
            ville = "Bouaké",
            domaine = "Bâtiment",
            metier = "Maçon",
            experience = "5 ans",
            dispo = "Immédiatement",
            zone = "Bouaké",
            presentation = "Travail soigné",
            isOnline = true
        )
        val uiState = FormUiState(
            nom = "Diabaté Moussa",
            ville = "Bouaké",
            whatsapp = "+2250777889900",
            selfWorkerRegistration = WorkerSelfRegistration(
                ownerUid = "u_self_1",
                providerId = "prov_self_1",
                status = ModerationStatus.ACCEPTEE.firestoreValue,
                isOnlineConfirmed = true
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = uiState,
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    currentUserId = "u_self_1",
                    providersState = StreamUiState.Success(listOf(selfProvider)),
                    myProviders = listOf(selfProvider),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
                    onOpenProfile = {},
                    onNomChange = {},
                    onVilleChange = {},
                    onWhatsappChange = {},
                    onOpenSelfWorkerForm = { selfClickCount += 1 },
                    onOpenRelativeWorkerForm = {},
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

        composeTestRule.onNodeWithTag("home_assistant_filant225_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_form_toggle_header"))
        composeTestRule.onNodeWithTag("home_form_toggle_header").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("choice_self_online_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
        composeTestRule.onNodeWithTag("self_already_online_badge", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("VOUS ÊTES DÉJÀ EN LIGNE", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Me mettre en ligne", useUnmergedTree = true)
            .assertDoesNotExist()
        composeTestRule.onNodeWithText("Pour vous-même", substring = true, useUnmergedTree = true)
            .assertDoesNotExist()

        // Relative option stays enabled
        composeTestRule.onNodeWithTag("choice_relative_online_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()

        // Clicking self option opens already-online dialog rather than opening the form
        composeTestRule.onNodeWithTag("choice_self_online_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, selfClickCount)

        composeTestRule.onNodeWithTag("self_already_online_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vous avez déjà été mis en ligne.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("self_view_online_button")
            .assertIsDisplayed()
            .assertTextContains("VOIR MA MISE EN LIGNE")
            .performClick()
        composeTestRule.waitForIdle()

        // Clicking VOIR MA MISE EN LIGNE opens the user's published provider sheet
        composeTestRule.onNodeWithTag("self_already_online_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithText("Travail soigné").assertIsDisplayed()
    }

    @Test
    fun paiementScreen_relativeWorkerFlow_showsRelativePersonalInfoInRecapRows() {
        val uiState = FormUiState(
            nom = "Compte Propriétaire",
            ville = "Daloa",
            whatsapp = "+2250700000001",
            workerListingTarget = WorkerListingTarget.RELATIVE,
            workerRelativeNom = "Proche Yao",
            workerRelativeVille = "San-Pédro",
            workerRelativeWhatsapp = "+2250102030405",
            domaine = "Électricité et plomberie",
            metier = "Électricien bâtiment",
            experience = "3 ans",
            dispo = "Immédiatement disponible",
            zone = "Partout en Côte d’Ivoire",
            activePaymentFlow = PaymentFlowType.WORKER_PROFILE
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = uiState,
                    onBack = {},
                    onConfirmWavePayment = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Proche Yao").assertIsDisplayed()
        composeTestRule.onNodeWithText("San-Pédro").assertIsDisplayed()
        composeTestRule.onNodeWithText("+2250102030405").assertIsDisplayed()
        composeTestRule.onNodeWithText("Compte Propriétaire").assertDoesNotExist()
        composeTestRule.onNodeWithText("+2250700000001").assertDoesNotExist()
    }

    @Test
    fun relativeMode_whatsappActivated_showsMyNumberAndRelativeNumberWith225Prefix() {
        var uiState by mutableStateOf(
            FormUiState(
                nom = "Compte Propriétaire",
                ville = "Abidjan",
                whatsapp = "+2250500112233",
                workerListingTarget = WorkerListingTarget.RELATIVE,
                isWorkerFormPopupOpen = true
            )
        )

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
                    onWorkerIncludeWhatsappChange = { checked ->
                        uiState = uiState.copy(includeWhatsapp = checked)
                    },
                    onRelativeWhatsappSourceChange = { source ->
                        uiState = uiState.copy(relativeWhatsappSource = source)
                    },
                    onRelativeWhatsappCustomNumberChange = { raw ->
                        uiState = uiState.copy(
                            relativeWhatsappSource = RelativeWhatsappSource.RELATIVE_NUMBER,
                            relativeWhatsappCustomNumber = extractIvorianLocalDigits(raw)
                        )
                    },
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

        composeTestRule.onNodeWithTag("relative_whatsapp_choice_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("submit_tarif_button")
            .performScrollTo()
            .assertTextContains("290", substring = true)

        // Activer WhatsApp et appel (+190 F CFA)
        composeTestRule.onNodeWithTag("worker_whatsapp_checkbox")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("submit_tarif_button")
            .performScrollTo()
            .assertTextContains("480", substring = true)
        composeTestRule.onNodeWithTag("relative_whatsapp_choice_section")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("relative_whatsapp_source_my_number")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("relative_whatsapp_my_number_value", useUnmergedTree = true)
            .assertTextContains("+2250500112233")
        composeTestRule.onNodeWithTag("relative_whatsapp_source_other_number")
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals("+2250500112233", uiState.resolvedWorkerWhatsappAndCallPhone)

        // Basculer sur NUMÉRO D'UN PROCHE -> affiche indicatif +225 et champ de saisie
        composeTestRule.onNodeWithTag("relative_whatsapp_source_other_number")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("relative_whatsapp_prefix_225", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("+225")
        composeTestRule.onNodeWithTag("relative_whatsapp_custom_input", useUnmergedTree = true)
            .performScrollTo()
            .performTextInput("0701020304")
        composeTestRule.waitForIdle()

        assertEquals("0701020304", uiState.relativeWhatsappCustomNumber)
        assertEquals("+2250701020304", uiState.resolvedWorkerWhatsappAndCallPhone)

        // Vérifier le collage avec +225 déjà présent sans duplication
        composeTestRule.onNodeWithTag("relative_whatsapp_custom_input", useUnmergedTree = true)
            .performTextReplacement("+225 01 44 55 66 77")
        composeTestRule.waitForIdle()
        assertEquals("0144556677", uiState.relativeWhatsappCustomNumber)
        assertEquals("+2250144556677", uiState.resolvedWorkerWhatsappAndCallPhone)
    }

    @Test
    fun selfMode_whatsappActivated_doesNotShowRelativeWhatsappChoice() {
        var uiState by mutableStateOf(
            FormUiState(
                nom = "Konan Serge",
                ville = "Yamoussoukro",
                whatsapp = "+2250701020304",
                workerListingTarget = WorkerListingTarget.SELF,
                isWorkerFormPopupOpen = true
            )
        )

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
                    onWorkerIncludeWhatsappChange = { checked ->
                        uiState = uiState.copy(includeWhatsapp = checked)
                    },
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

        composeTestRule.onNodeWithTag("worker_whatsapp_checkbox")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("relative_whatsapp_choice_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("relative_whatsapp_source_my_number").assertDoesNotExist()
        composeTestRule.onNodeWithTag("relative_whatsapp_source_other_number").assertDoesNotExist()
    }

    @Test
    fun paiementScreen_relativeWorkerFlow_displaysChosenRelativeWhatsappNumberInRecap() {
        val uiState = FormUiState(
            nom = "Compte Propriétaire",
            ville = "Abidjan",
            whatsapp = "+2250500112233",
            workerListingTarget = WorkerListingTarget.RELATIVE,
            workerRelativeNom = "Kouassi Ange",
            workerRelativeVille = "Bouaké",
            workerRelativeWhatsapp = "+2250102030405",
            domaine = "Couture et mode",
            metier = "Couturière",
            experience = "4 ans",
            dispo = "Immédiatement disponible",
            zone = "Partout en Côte d’Ivoire",
            includeWhatsapp = true,
            relativeWhatsappSource = RelativeWhatsappSource.RELATIVE_NUMBER,
            relativeWhatsappCustomNumber = "0701020304",
            activePaymentFlow = PaymentFlowType.WORKER_PROFILE
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = uiState,
                    onBack = {},
                    onConfirmWavePayment = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("payment_amount_number").assertTextContains("480")
        composeTestRule.onNodeWithText("Activé (+190 F CFA) · +2250701020304")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun relativePublishedProvider_whatsappAndCallUseSelectedOrEnteredNumber() {
        val relativeProvider = ServiceProvider(
            id = "prov_rel_wa",
            ownerUid = "u_owner",
            targetType = WorkerProviderTargetType.RELATIVE,
            nom = "Kouassi Ange",
            ville = "Bouaké",
            domaine = "Couture et mode",
            metier = "Couturière",
            contactPhone = "+2250102030405",
            ownerPhone = "+2250701020304",
            showWhatsapp = true,
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            isOnline = true
        )

        val sharePayload = relativeProvider.toWhatsappSharePayload()
        assertEquals("+2250701020304", sharePayload.phone)

        var calledPhone = ""
        var openedPayload: PublicationWhatsappSharePayload? = null

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "viewer_uid",
                    providersState = StreamUiState.Success(listOf(relativeProvider)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSendServiceRequest = { _, _, _ -> },
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onCallOwner = { calledPhone = it },
                    onOpenWhatsappPublication = { openedPayload = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("provider_whatsapp_icon_prov_rel_wa").performClick()
        assertEquals("+2250701020304", openedPayload?.phone)

        composeTestRule.onNodeWithTag("provider_call_icon_prov_rel_wa").performClick()
        assertEquals("+2250701020304", calledPhone)
    }

    @Test
    fun relativePublishedProvider_explicitWhatsappNumber_opensDirectWithInfoAndMainImage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleBmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val jpegBytes = ByteArrayOutputStream().use { out ->
            sampleBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.toByteArray()
        }
        sampleBmp.recycle()
        val mainImageBase64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)

        val relativeWithCustomWhatsapp = ServiceProvider(
            id = "prov_rel_direct",
            ownerUid = "u_owner",
            targetType = WorkerProviderTargetType.RELATIVE,
            nom = "Yao Mariam",
            ville = "Yopougon",
            domaine = "Coiffure et beauté",
            metier = "Coiffeuse tresseuse",
            experience = "6 ans",
            dispo = "Temps plein",
            zone = "Abidjan et environs",
            presentation = "Tresses rapides et soignées.",
            contactPhone = "+2250102030405",
            ownerPhone = "+2250500112233",
            whatsappNumber = "+2250708091011",
            whatsappSource = RelativeWhatsappSource.RELATIVE_NUMBER.name,
            showWhatsapp = true,
            photoDataList = listOf(mainImageBase64, "second_photo_ignored"),
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            isOnline = true
        )

        val relativeWithMyNumber = ServiceProvider(
            id = "prov_rel_mynum",
            ownerUid = "u_owner",
            targetType = WorkerProviderTargetType.RELATIVE,
            nom = "Bamba Idriss",
            ville = "Abobo",
            domaine = "Bâtiment",
            metier = "Carreleur",
            contactPhone = "+2250144556677",
            ownerPhone = "+2250500112233",
            whatsappNumber = "+2250500112233",
            whatsappSource = RelativeWhatsappSource.MY_NUMBER.name,
            showWhatsapp = true,
            photoDataList = listOf(mainImageBase64),
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            isOnline = true
        )

        assertEquals("+2250708091011", relativeWithCustomWhatsapp.resolvedWhatsappPhone())
        assertEquals("+2250500112233", relativeWithMyNumber.resolvedWhatsappPhone())

        val directPayloads = mutableListOf<PublicationWhatsappSharePayload>()
        var showHome by mutableStateOf(false)

        composeTestRule.setContent {
            RelationMgTheme {
                if (showHome) {
                    HomeScreen(
                        uiState = FormUiState(),
                        unreadCount = 0,
                        scrollRequests = emptyFlow(),
                        currentUserId = "visitor_uid",
                        providersState = StreamUiState.Success(listOf(relativeWithCustomWhatsapp)),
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
                        onOpenWhatsappPublication = { directPayloads.add(it) }
                    )
                } else {
                    ApercuScreen(
                        currentUserId = "visitor_uid",
                        providersState = StreamUiState.Success(
                            listOf(relativeWithCustomWhatsapp, relativeWithMyNumber)
                        ),
                        conversations = emptyList(),
                        unreadCount = 0,
                        isSendingMessage = false,
                        onBack = {},
                        onOpenInbox = {},
                        onOpenConversation = {},
                        onSendServiceRequest = { _, _, _ -> },
                        onToggleOnline = {},
                        onDeleteProvider = {},
                        onOpenWhatsappPublication = { directPayloads.add(it) }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Visitor clicks WhatsApp icon on Apercu card for RELATIVE_NUMBER
        composeTestRule.onNodeWithTag("provider_whatsapp_icon_prov_rel_direct").performClick()
        assertEquals(1, directPayloads.size)
        val firstPayload = directPayloads[0]
        assertEquals("+2250708091011", firstPayload.phone)
        assertEquals(mainImageBase64, firstPayload.firstImageBase64)
        val formattedMsg = formatPublicationWhatsappShareMessage(context, firstPayload)
        assertTrue(formattedMsg.contains("Yao Mariam"))
        assertTrue(formattedMsg.contains("Coiffeuse tresseuse"))
        assertTrue(formattedMsg.contains("Tresses rapides et soignées."))

        val shareUri = ImageCompressionHelper.createWhatsappShareImageUri(
            context = context,
            rawBase64 = firstPayload.firstImageBase64
        )
        assertTrue(shareUri != null)
        val digits = normalizeWhatsappInternationalDigits(firstPayload.phone)
        assertEquals("2250708091011", digits)
        val directIntents = buildWhatsappDirectViewIntents(
            rawPhone = firstPayload.phone,
            prefilledMessage = formattedMsg,
            addNewTaskFlag = true
        )
        assertTrue(directIntents.isNotEmpty())
        assertTrue(directIntents.all { it.action == Intent.ACTION_VIEW })
        val primaryIntent = directIntents.first()
        assertEquals("com.whatsapp", primaryIntent.`package`)
        assertEquals("2250708091011", primaryIntent.data?.getQueryParameter("phone"))
        assertEquals(formattedMsg, primaryIntent.data?.getQueryParameter("text"))

        // Visitor clicks WhatsApp icon on Apercu card for MY_NUMBER -> preserves account number
        composeTestRule.onNodeWithTag("provider_whatsapp_icon_prov_rel_mynum").performClick()
        assertEquals(2, directPayloads.size)
        assertEquals("+2250500112233", directPayloads[1].phone)

        // Visitor clicks WhatsApp icon on HomeScreen card
        showHome = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("provider_whatsapp_icon_prov_rel_direct"))
        composeTestRule.onNodeWithTag("provider_whatsapp_icon_prov_rel_direct").performClick()
        assertEquals(3, directPayloads.size)
        assertEquals("+2250708091011", directPayloads[2].phone)
        assertEquals(mainImageBase64, directPayloads[2].firstImageBase64)
    }
}
