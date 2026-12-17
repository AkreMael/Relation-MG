package com.example.ui

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.ModerationStatus
import com.example.data.ModerationVisibility
import com.example.data.PartnerActivityType
import com.example.data.PartnershipRepository
import com.example.data.ProfessionalStudyProfile
import com.example.data.RelationRepository
import com.example.data.SecurityCodeManager
import com.example.data.UserSessionStore
import com.example.ui.components.ProvideFieldSpeech
import com.example.ui.theme.RelationMgTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import java.io.File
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ProfessionalStudyUiTest {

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
    fun homeScreen_keepsTopApercuBannerAndNavigatesToStudyPageWithoutInlineForm() {
        var topApercuClicks = 0
        var openStudyPageClicks = 0

        composeTestRule.setContent {
            RelationMgTheme {
                ProvideFieldSpeech {
                    HomeScreen(
                        uiState = FormUiState(),
                        unreadCount = 0,
                        scrollRequests = emptyFlow(),
                        onNavigateToApercu = { topApercuClicks++ },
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
                        onNavigateToProfessionalStudy = { openStudyPageClicks++ }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Top Aperçu banner untouched and interactive
        composeTestRule.onNodeWithTag("banner_apercu_top").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("banner_apercu_top").performClick()
        assertEquals(1, topApercuClicks)

        // Old bottom Aperçu banner removed
        composeTestRule.onNodeWithTag("banner_apercu_bottom").assertDoesNotExist()

        // Study inline form & profile cards must NOT be embedded directly in HomeScreen
        composeTestRule.onNodeWithTag("prof_study_fill_cta_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("prof_study_inline_form").assertDoesNotExist()
        composeTestRule.onNodeWithTag("prof_study_profiles_container").assertDoesNotExist()

        // Menu banner opens the standalone ProfessionalStudyScreen
        composeTestRule.onNodeWithTag("prof_study_banner_title").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_banner_title")
            .assertTextEquals("MISE EN LIGNE PROFESSIONNELLE – NOUVELLE ÉTUDE")
        composeTestRule.onNodeWithTag("banner_professional_study").performScrollTo().performClick()
        assertEquals(1, openStudyPageClicks)
    }

    @Test
    fun professionalStudyScreen_displaysTitleDescriptionButtonFormAndValidatedCards() {
        var toggleExpandedClicks = 0
        var downloadedStudy: ProfessionalStudyProfile? = null

        val validatedStudy = ProfessionalStudyProfile(
            id = "study_1",
            ownerUid = "other_user",
            visibility = ModerationVisibility.PUBLIC,
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            fullName = "Kouadio Jean-Marc",
            city = "Abidjan",
            phoneWhatsapp = "0701020304",
            studyField = "Informatique",
            institution = "Université Félix Houphouët-Boigny",
            educationLevel = "Master · Master 2",
            specialty = "Développement Web & Réseaux",
            skills = "Développement Web, Réseaux",
            experiences = "Stage 6 mois en génie logiciel",
            cvFileName = "cv_kouadio.pdf",
            cvMimeType = "application/pdf",
            cvDataBase64 = "JVBERi0xLjQ="
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ProvideFieldSpeech {
                    ProfessionalStudyScreen(
                        studyForm = ProfessionalStudyFormState(isExpanded = true),
                        publicStudiesState = StreamUiState.Success(listOf(validatedStudy)),
                        myStudies = emptyList(),
                        currentUserId = "viewer_user",
                        onBack = {},
                        onToggleFormExpanded = { toggleExpandedClicks++ },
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
                        onDownloadOrOpenCv = { downloadedStudy = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("prof_study_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_page_title")
            .assertTextEquals("Formulaire de nouvelle étude élevée")
        composeTestRule.onNodeWithTag("prof_study_page_description")
            .assertTextEquals("Espace dédié aux étudiants et professionnels à la recherche d'opportunités d'emploi. Parcourez les profils déjà en ligne.")
        composeTestRule.onNodeWithTag("prof_study_fill_cta_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Formulaire d'étudiants qualifié").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_fill_cta_button").performClick()
        assertEquals(1, toggleExpandedClicks)

        // Expanded inline form fields (dropdowns + free text + audio icons + CV + submit)
        composeTestRule.onNodeWithTag("prof_study_input_full_name").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_audio_full_name").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_select_level").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_audio_level").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_select_diploma").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_audio_diploma").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_select_study_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_audio_study_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_input_institution").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_input_specialty").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_input_skills").assertDoesNotExist()
        composeTestRule.onNodeWithTag("prof_study_input_description").assertDoesNotExist()
        composeTestRule.onNodeWithTag("prof_study_input_experiences").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_join_cv_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_submit_button").performScrollTo().assertIsDisplayed()

        // Validated profile card visible below for all users
        composeTestRule.onNodeWithTag("prof_study_lazy_list")
            .performScrollToNode(hasTestTag("prof_study_profiles_container"))
        composeTestRule.onNodeWithTag("prof_study_profiles_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_lazy_list")
            .performScrollToNode(hasTestTag("prof_study_card_study_1"))
        composeTestRule.onNodeWithTag("prof_study_card_study_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kouadio Jean-Marc").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_validated_badge_study_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_download_cv_study_1").performScrollTo().performClick()
        assertEquals("study_1", downloadedStudy?.id)
    }

    @Test
    fun studyViewModelAndPaymentScreen_requireCvAndConfirmationAndShow290Cfa() {
        val repo = RelationRepository(firestore, auth)
        val vm = MainViewModel(
            currentUserId = "study_user",
            initialDisplayName = "Aya",
            repository = repo,
            sessionStore = UserSessionStore(context),
            securityCodeManager = SecurityCodeManager(context)
        )

        vm.onStudyFullNameChange("Aya Konan")
        vm.onStudyCityChange("Bouaké")
        vm.onStudyPhoneChange("0708091011")
        vm.onStudyEducationLevelOptionSelected("Master")
        vm.onStudyDiplomaOptionSelected("Master 1")
        vm.onStudyFieldOptionSelected("Comptabilité")
        vm.onStudyInstitutionChange("INP-HB Yamoussoukro")
        vm.onStudySpecialtyChange("Audit financier")

        assertEquals("Master · Master 1", vm.uiState.value.professionalStudyForm.resolvedCombinedEducationLevel)
        assertEquals("Comptabilité", vm.uiState.value.professionalStudyForm.resolvedStudyField)

        // Without CV: validation blocks payment confirmation and marks CV invalid
        vm.validateAndSubmitProfessionalStudy("Champs requis", "CV requis")
        assertTrue(ProfessionalStudyFieldKey.CV in vm.uiState.value.professionalStudyForm.invalidFields)
        assertNull(vm.uiState.value.pendingPrePaymentConfirmationFlow)

        // Attach real temp PDF CV via CvStorageHelper
        val pdfFile = File(context.cacheDir, "mon_cv_test.pdf").apply {
            writeText("%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF")
        }
        vm.attachProfessionalStudyCv(
            context = context,
            uri = Uri.fromFile(pdfFile),
            invalidFormatMsg = "Format invalide",
            tooLargeMsg = "Trop volumineux",
            readErrorMsg = "Erreur lecture"
        )
        val deadlineMs = System.currentTimeMillis() + 5_000L
        while (!vm.uiState.value.professionalStudyForm.hasCvAttached && System.currentTimeMillis() < deadlineMs) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue(
            "Expected CV to be attached asynchronously",
            vm.uiState.value.professionalStudyForm.hasCvAttached
        )
        assertEquals("mon_cv_test.pdf", vm.uiState.value.professionalStudyForm.cvFileName)

        // Now validate -> triggers PrePublicationConfirmationDialog for PROFESSIONAL_STUDY
        vm.validateAndSubmitProfessionalStudy("Champs requis", "CV requis")
        assertEquals(
            PaymentFlowType.PROFESSIONAL_STUDY,
            vm.uiState.value.pendingPrePaymentConfirmationFlow
        )
        assertFalse(vm.uiState.value.professionalStudyForm.isValidatedForPayment)

        // RETOUR keeps values editable
        vm.dismissPrePaymentConfirmation()
        assertNull(vm.uiState.value.pendingPrePaymentConfirmationFlow)
        assertEquals("Aya Konan", vm.uiState.value.professionalStudyForm.fullName)

        // Re-submit & VALIDER -> ready for payment at 290 F CFA
        vm.validateAndSubmitProfessionalStudy("Champs requis", "CV requis")
        vm.confirmPrePaymentAndProceed()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertEquals(PaymentFlowType.PROFESSIONAL_STUDY, vm.uiState.value.activePaymentFlow)
        assertTrue(vm.uiState.value.professionalStudyForm.isValidatedForPayment)
        val navEvent = runBlocking {
            withTimeout(2_000L) { vm.events.first { it is UiEvent.NavigateToPaiement } }
        }
        assertEquals(UiEvent.NavigateToPaiement, navEvent)

        // Render PaiementScreen and check 290 F CFA & summary details
        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = vm.uiState.value,
                    onBack = {},
                    onConfirmWavePayment = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("payment_amount_number").assertTextEquals("290")
        composeTestRule.onNodeWithText("F CFA").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aya Konan").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("mon_cv_test.pdf").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun adminScreen_displaysStudyCardWithCvDownloadAndAcceptsToAlreadyAccepted() {
        val pendingStudy = ProfessionalStudyProfile(
            id = "st_pending",
            ownerUid = "u1",
            visibility = ModerationVisibility.PENDING_VALIDATION,
            moderationStatus = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
            fullName = "Bamba Moussa",
            city = "Abidjan",
            phoneWhatsapp = "0501020304",
            studyField = "Génie Civil",
            institution = "ESBTP",
            educationLevel = "Ingénieur",
            specialty = "Travaux publics",
            skills = "AutoCAD, Béton armé",
            cvFileName = "cv_bamba.pdf",
            cvMimeType = "application/pdf",
            cvDataBase64 = "JVBERi0xLjQ="
        )
        val acceptedStudy = pendingStudy.copy(
            id = "st_accepted",
            visibility = ModerationVisibility.PUBLIC,
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue
        )

        var openedCvId: String? = null
        var acceptedId: String? = null

        composeTestRule.setContent {
            RelationMgTheme {
                ProvideFieldSpeech {
                    AdminPartnershipsScreen(
                        isAdmin = true,
                        requests = emptyList(),
                        privateProfiles = emptyList(),
                        publicProfiles = emptyList(),
                        spaces = emptyList(),
                        publications = emptyList(),
                        payments = emptyList(),
                        formConfigs = mapOf(PartnerActivityType.ENTREPRISE to PartnershipRepository.let {
                            com.example.data.DefaultPartnershipFormSchemas.defaultConfigFor(PartnerActivityType.ENTREPRISE)
                        }),
                        onBack = {},
                        onDecideRequest = { _, _, _, _ -> },
                        onSetPartnerStatus = { _, _, _ -> },
                        onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, onDone -> onDone() },
                        onTogglePublicationHidden = {},
                        onDeletePublication = {},
                        onConfirmOrRejectPayment = { _, _, _ -> },
                        onSaveFormConfig = { _, _, _, _, onDone -> onDone() },
                        professionalStudies = listOf(pendingStudy, acceptedStudy),
                        onDecideProfessionalStudy = { id, accept, _, _ ->
                            if (accept) acceptedId = id
                        },
                        onOpenStudyCv = { openedCvId = it.id }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_tab_publications").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_pub_cat_studies").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_study_card_st_pending").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_study_open_cv_st_pending").performScrollTo().performClick()
        assertEquals("st_pending", openedCvId)

        composeTestRule.onNodeWithTag("admin_study_accept_st_pending").performScrollTo().performClick()
        assertEquals("st_pending", acceptedId)

        composeTestRule.onNodeWithTag("admin_study_accept_st_accepted").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithText("DÉJÀ ACCEPTÉ").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun structuredDropdowns_adaptDiplomasByLevelAndRevealAutrePrecisionInputs() {
        val repo = RelationRepository(firestore, auth)
        val vm = MainViewModel(
            currentUserId = "study_user_2",
            initialDisplayName = "Koffi",
            repository = repo,
            sessionStore = UserSessionStore(context),
            securityCodeManager = SecurityCodeManager(context)
        )

        // Verify dynamic diploma options adapt to selected Niveau d'études
        assertTrue("BAC D" in ProfessionalStudyOptions.diplomaOptionsForLevel("Baccalauréat"))
        assertTrue("BEPC" in ProfessionalStudyOptions.diplomaOptionsForLevel("Collège"))
        assertTrue("BTS" in ProfessionalStudyOptions.diplomaOptionsForLevel("BTS / DUT"))
        assertTrue("Licence 3 / Licence" in ProfessionalStudyOptions.diplomaOptionsForLevel("Licence"))
        assertFalse("BEPC" in ProfessionalStudyOptions.diplomaOptionsForLevel("Master"))

        // Selecting a new Niveau d'études resets an incompatible diploma
        vm.onStudyEducationLevelOptionSelected("Baccalauréat")
        vm.onStudyDiplomaOptionSelected("BAC D")
        assertEquals("Baccalauréat · BAC D", vm.uiState.value.professionalStudyForm.educationLevel)
        vm.onStudyEducationLevelOptionSelected("Licence")
        assertEquals("", vm.uiState.value.professionalStudyForm.diplomaOption)

        // Selecting "Autre" displays manual precision inputs in UI
        vm.onStudyEducationLevelOptionSelected("Autre")
        vm.onStudyDiplomaOptionSelected("Autre")
        vm.onStudyFieldOptionSelected("Autre")
        vm.setProfessionalStudyFormExpanded(true)

        composeTestRule.setContent {
            RelationMgTheme {
                ProvideFieldSpeech {
                    ProfessionalStudyScreen(
                        studyForm = vm.uiState.value.professionalStudyForm,
                        publicStudiesState = StreamUiState.Success(emptyList()),
                        myStudies = emptyList(),
                        currentUserId = "study_user_2",
                        onBack = {},
                        onToggleFormExpanded = vm::toggleProfessionalStudyFormExpanded,
                        onCollapseForm = { vm.setProfessionalStudyFormExpanded(false) },
                        onFullNameChange = vm::onStudyFullNameChange,
                        onCityChange = vm::onStudyCityChange,
                        onPhoneChange = vm::onStudyPhoneChange,
                        onStudyFieldOptionSelect = vm::onStudyFieldOptionSelected,
                        onStudyFieldCustomChange = vm::onStudyFieldCustomChange,
                        onInstitutionChange = vm::onStudyInstitutionChange,
                        onEducationLevelOptionSelect = vm::onStudyEducationLevelOptionSelected,
                        onEducationLevelCustomChange = vm::onStudyEducationLevelCustomChange,
                        onDiplomaOptionSelect = vm::onStudyDiplomaOptionSelected,
                        onDiplomaCustomChange = vm::onStudyDiplomaCustomChange,
                        onSpecialtyChange = vm::onStudySpecialtyChange,
                        onSkillsChange = vm::onStudySkillsChange,
                        onExperiencesChange = vm::onStudyExperiencesChange,
                        onDescriptionChange = vm::onStudyDescriptionChange,
                        onPickPhoto = {},
                        onClearPhoto = {},
                        onPickCv = {},
                        onClearCv = {},
                        onSubmitClick = {},
                        onCancelEditRefused = {},
                        onResubmitRefusedStudy = {},
                        onDeleteStudy = {},
                        onDownloadOrOpenCv = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("prof_study_input_level_other").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_audio_level_other").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_input_diploma_other").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_audio_diploma_other").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_input_study_field_other").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prof_study_audio_study_field_other").performScrollTo().assertIsDisplayed()

        // Resubmit prefill parses both predefined and custom values back accurately
        val refused = ProfessionalStudyProfile(
            id = "ref_1",
            ownerUid = "study_user_2",
            fullName = "Koffi Serge",
            city = "Abidjan",
            phoneWhatsapp = "0701020304",
            studyField = "Architecture intérieure",
            institution = "ESBTP",
            educationLevel = "Baccalauréat · BAC D",
            specialty = "Design",
            skills = "AutoCAD"
        )
        vm.startEditRefusedProfessionalStudy(refused)
        val restored = vm.uiState.value.professionalStudyForm
        assertEquals("Baccalauréat", restored.educationLevelOption)
        assertEquals("BAC D", restored.diplomaOption)
        assertEquals("Autre", restored.studyFieldOption)
        assertEquals("Architecture intérieure", restored.studyFieldCustom)
    }
}
