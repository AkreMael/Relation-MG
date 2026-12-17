package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.BoutiqueCategory
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnershipRepository
import com.example.data.RelationRepository
import com.example.data.SecurityCodeManager
import com.example.data.UserSessionStore
import com.example.ui.components.PrePublicationConfirmationDialog
import com.example.ui.theme.RelationMgTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class PrePublicationAndUiPolishTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            val newApp = FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("com.aistudio.relationmg.kxpqzm")
                    .setProjectId("relation-mg-test")
                    .setApiKey("fake-api-key")
                    .build()
            )
            FirebaseFirestore.getInstance(newApp).apply {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                    .build()
            }
            newApp
        } else {
            FirebaseApp.getInstance()
        }
        firestore = FirebaseFirestore.getInstance(app)
        auth = FirebaseAuth.getInstance(app)
    }

    @Test
    fun prePublicationDialog_displaysExactWarningTextAndButtons() {
        var dismissedCount = 0
        var confirmedCount = 0
        var showDialog by mutableStateOf(true)

        composeTestRule.setContent {
            RelationMgTheme {
                if (showDialog) {
                    PrePublicationConfirmationDialog(
                        onDismiss = {
                            dismissedCount++
                            showDialog = false
                        },
                        onConfirm = {
                            confirmedCount++
                            showDialog = false
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("pre_publication_confirmation_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "ATTENTION : Après validation de votre publication, vous ne pourrez plus modifier les informations envoyées. Veuillez vérifier que toutes vos informations sont correctes avant de continuer."
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("pre_publication_confirm_back_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("RETOUR").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pre_publication_confirm_validate_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("VALIDER").assertIsDisplayed()

        // RETOUR closes dialog without confirming
        composeTestRule.onNodeWithTag("pre_publication_confirm_back_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, dismissedCount)
        assertEquals(0, confirmedCount)
        composeTestRule.onNodeWithTag("pre_publication_confirmation_dialog").assertDoesNotExist()

        // Reopen and click VALIDER
        showDialog = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pre_publication_confirm_validate_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, dismissedCount)
        assertEquals(1, confirmedCount)
    }

    @Test
    fun mainViewModel_workerAndBoutiqueForms_requireConfirmationAndPreserveEditableDataOnRetour() = runBlocking {
        val repo = RelationRepository(firestore, auth)
        val vm = MainViewModel(
            currentUserId = "user_test",
            initialDisplayName = "Test",
            repository = repo,
            sessionStore = UserSessionStore(context),
            securityCodeManager = SecurityCodeManager(context)
        )

        // 1. Worker profile form: fill valid fields -> validateAndSubmit opens confirmation instead of payment
        vm.onNomChange("Kouassi Jean")
        vm.onVilleChange("Abidjan")
        vm.onWhatsappChange("0701020304")
        vm.onDomaineSelect("Électricité et plomberie")
        vm.onMetierChange("Électricien")
        vm.onPresentationChange("Installation et dépannage rapide")
        vm.onOpportuniteChange("Nouvelles missions")
        // Inject photo via internal list state workaround? No, test validateAndSubmit with missing photo stays invalid first
        vm.validateAndSubmit("Autre zone à préciser", "Remplissez tous les champs")
        assertNull(vm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertFalse(vm.uiState.value.isValidatedForPayment)

        // Add photo via valid content-less URI? Wait - addPhotos checks contentResolver MIME, so let's test Boutique too and verify photo-less worker doesn't skip validation
        // Now test Boutique form end-to-end with pre-confirmation:
        vm.onBoutiqueSelectorChange(BoutiqueCategory.VENTE)
        vm.proceedToSelectedBoutiqueForm("Choisir type")
        vm.onBoutiqueTitleChange("Téléphone Samsung")
        vm.onBoutiquePriceChange("95000")
        vm.onBoutiqueDescriptionChange("Très bon état avec chargeur")

        // Before adding photo: invalid -> no confirmation dialog
        vm.validateAndSubmitBoutiqueForPayment("Champs obligatoires", "Téléphone requis")
        assertNull(vm.uiState.value.pendingPrePaymentConfirmationFlow)

        // Select a valid image URI
        vm.addBoutiquePickedPhotos(
            context = context,
            uris = listOf(Uri.parse("file:///tmp/photo_test.jpg")),
            notImageFormat = "%1\$s pas image",
            tooLargeFormat = "%1\$s trop grand",
            maxPhotosFormat = "%1\$d max"
        )
        assertEquals(1, vm.uiState.value.boutiqueForm.photos.size)

        vm.validateAndSubmitBoutiqueForPayment("Champs obligatoires", "Téléphone requis")
        assertEquals(PaymentFlowType.BOUTIQUE_LISTING, vm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertFalse(vm.uiState.value.boutiqueForm.isValidatedForPayment)

        // RETOUR closes dialog, keeps all entered data and allows editing
        vm.dismissPrePaymentConfirmation()
        assertNull(vm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertEquals("Téléphone Samsung", vm.uiState.value.boutiqueForm.title)
        assertEquals("95000", vm.uiState.value.boutiqueForm.priceText)
        assertEquals("Très bon état avec chargeur", vm.uiState.value.boutiqueForm.description)
        assertEquals(1, vm.uiState.value.boutiqueForm.photos.size)
        vm.onBoutiqueTitleChange("Téléphone Samsung Pro")
        assertEquals("Téléphone Samsung Pro", vm.uiState.value.boutiqueForm.title)

        // Re-submit & VALIDER -> navigates to payment
        vm.validateAndSubmitBoutiqueForPayment("Champs obligatoires", "Téléphone requis")
        assertEquals(PaymentFlowType.BOUTIQUE_LISTING, vm.uiState.value.pendingPrePaymentConfirmationFlow)
        vm.confirmPrePaymentAndProceed()

        assertNull(vm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertTrue(vm.uiState.value.boutiqueForm.isValidatedForPayment)
        val navEvent = withTimeout(2_000L) { vm.events.first { it is UiEvent.NavigateToPaiement } }
        assertEquals(UiEvent.NavigateToPaiement, navEvent)

        // Worker profile with valid photo also triggers WORKER_PROFILE confirmation and preserves fields on RETOUR
        vm.addPickedPhotos(
            context = context,
            uris = listOf(Uri.parse("file:///tmp/worker_photo.jpg")),
            notImageFormat = "%1\$s pas image",
            tooLargeFormat = "%1\$s trop grand",
            maxPhotosMsg = "3 max"
        )
        vm.validateAndSubmit("Autre zone à préciser", "Remplissez tous les champs")
        assertEquals(PaymentFlowType.WORKER_PROFILE, vm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertFalse(vm.uiState.value.isValidatedForPayment)
        vm.dismissPrePaymentConfirmation()
        assertNull(vm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertEquals("Kouassi Jean", vm.uiState.value.nom)
        vm.onNomChange("Kouassi Jean-Luc")
        assertEquals("Kouassi Jean-Luc", vm.uiState.value.nom)
    }

    @Test
    fun partnershipViewModel_applicationAndPartnerPublication_requireConfirmationBeforePayment() = runBlocking {
        val partnerRepo = PartnershipRepository(firestore, auth)
        val relationRepo = RelationRepository(firestore, auth)
        val pvm = PartnershipViewModel(
            currentUserId = "u_partner",
            userEmail = "partner@test.com",
            repository = partnerRepo,
            relationRepository = relationRepo
        )

        // 1. Partnership application form
        pvm.selectActivityType(PartnerActivityType.ENTREPRISE)
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_COMPANY_NAME, "Ivoire Build")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_MANAGER_NAME, "Jean Kouassi")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL, "BTP et Construction")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_CITY, "Abidjan")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_ADDRESS, "Cocody Riviera 2")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_PHONE, "0700112233")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_GMAIL, "contact@ivoirebuild.ci")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_DESCRIPTION, "Construction et rénovation complète")
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_SERVICES, "Maçonnerie, peinture, électricité")

        pvm.validateAndSubmitOrContinuePayment("Champs obligatoires")
        assertEquals(
            PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION,
            pvm.uiState.value.pendingPrePaymentConfirmationFlow
        )
        assertFalse(pvm.uiState.value.isValidatedForSpacePayment)

        // RETOUR preserves values & allows editing
        pvm.dismissPrePaymentConfirmation()
        assertNull(pvm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertEquals("Ivoire Build", pvm.uiState.value.formFieldValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME])
        pvm.onFormFieldChange(DefaultPartnershipFormSchemas.KEY_COMPANY_NAME, "Ivoire Build Plus")
        assertEquals("Ivoire Build Plus", pvm.uiState.value.formFieldValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME])

        // Re-submit & VALIDER -> emits payment navigation
        pvm.validateAndSubmitOrContinuePayment("Champs obligatoires")
        pvm.confirmPrePaymentAndProceed()
        assertTrue(pvm.uiState.value.isValidatedForSpacePayment)
        val spaceNav = withTimeout(2_000L) { pvm.events.first() }
        assertEquals(
            PartnershipEvent.NavigateToPartnershipPayment(PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION),
            spaceNav
        )

        // 2. Mon Espace Partner Publication form
        val partnerProfile = PartnerPublicProfile(
            id = "p_1",
            partnerId = "p_1",
            ownerUid = "u_partner",
            companyName = "Ivoire Build Plus",
            city = "Abidjan",
            publicPhone = "0700112233",
            publicActive = true,
            spaceEnabled = true
        )
        pvm.startNewPublicationDraft(partnerProfile)
        pvm.onPubTitleChange("Offre peinture")
        pvm.onPubDescriptionChange("Peinture intérieure professionnelle")
        pvm.addPubPhotos(context, listOf(Uri.parse("file:///tmp/pub_photo.jpg")))

        pvm.submitOrEditPartnerPublication(context, partnerProfile) {}
        assertEquals(PaymentFlowType.PARTNER_PUBLICATION, pvm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertFalse(pvm.uiState.value.isValidatedForPubPayment)

        // RETOUR preserves publication form data
        pvm.dismissPrePaymentConfirmation()
        assertNull(pvm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertEquals("Offre peinture", pvm.uiState.value.pubTitle)

        // Re-submit & VALIDER -> proceeds to payment
        pvm.submitOrEditPartnerPublication(context, partnerProfile) {}
        pvm.confirmPrePaymentAndProceed()
        assertTrue(pvm.uiState.value.isValidatedForPubPayment)
        val pubNav = withTimeout(2_000L) { pvm.events.first() }
        assertEquals(
            PartnershipEvent.NavigateToPartnershipPayment(PaymentFlowType.PARTNER_PUBLICATION),
            pubNav
        )
    }

    @Test
    fun startupSplash_usesReducedLogoDimensionsAndCompletesCleanly() {
        composeTestRule.mainClock.autoAdvance = false
        var isAppReady by mutableStateOf(false)
        var finished = false

        composeTestRule.setContent {
            RelationMgTheme {
                StartupSplashScreen(
                    isAppReady = isAppReady,
                    onSplashFinished = { finished = true }
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(
            StartupSplashDefaults.SPIN_DURATION_MS +
                StartupSplashDefaults.CROSS_DURATION_MS +
                StartupSplashDefaults.MIN_SETTLED_HOLD_MS
        )

        val relBounds = composeTestRule.onNodeWithTag("splash_logo_relation_mg").getUnclippedBoundsInRoot()
        val filantBounds = composeTestRule.onNodeWithTag("splash_logo_filant225").getUnclippedBoundsInRoot()

        val relWidth = relBounds.right - relBounds.left
        val relHeight = relBounds.bottom - relBounds.top
        val filantWidth = filantBounds.right - filantBounds.left
        val filantHeight = filantBounds.bottom - filantBounds.top

        assertTrue("Expected reduced width <= 84dp, got $relWidth", relWidth <= 84.dp)
        assertTrue("Expected reduced height <= 84dp, got $relHeight", relHeight <= 84.dp)
        assertTrue("Expected reduced width <= 84dp, got $filantWidth", filantWidth <= 84.dp)
        assertTrue("Expected reduced height <= 84dp, got $filantHeight", filantHeight <= 84.dp)
        assertTrue("Expected clear vertical gap between stacked logos", relBounds.bottom <= filantBounds.top)

        isAppReady = true
        composeTestRule.mainClock.advanceTimeBy(StartupSplashDefaults.EXIT_FADE_MS + 150L)
        assertTrue(finished)
    }

    @Test
    fun homeScreen_displaysAnimatedColoredGlowLineUnderScrollingText() {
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

        val marqueeBounds = composeTestRule.onNodeWithTag("news_announcement_marquee").getUnclippedBoundsInRoot()
        val lineBounds = composeTestRule.onNodeWithTag("menu_animated_color_line").getUnclippedBoundsInRoot()
        val lineHeight = lineBounds.bottom - lineBounds.top

        composeTestRule.onNodeWithTag("menu_animated_color_line").assertExists()
        assertTrue("Line should sit cleanly below marquee text", lineBounds.top >= marqueeBounds.bottom)
        assertTrue("Line height should be small and discreet (<= 10dp), got $lineHeight", lineHeight <= 10.dp)
    }
}
