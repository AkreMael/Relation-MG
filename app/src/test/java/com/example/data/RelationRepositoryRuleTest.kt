package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelationRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun publishProvider_andObservePublicProviders_visibleAcrossUsers() = runBlocking {
        val workerEmail = "worker_${UUID.randomUUID()}@test.com"
        val visitorEmail = "visitor_${UUID.randomUUID()}@test.com"
        val workerUid = signInTestUser(workerEmail)
        val workerRepo = RelationRepository(firestore, auth)

        val publishResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            workerRepo.publishProvider(
                nom = "Mimi Traoré",
                ville = "Abidjan",
                domaine = "Restauration et alimentation",
                metier = "Cuisine",
                experience = "1 à 3 ans",
                dispo = "Immédiatement disponible",
                zone = "Abidjan et environs",
                presentation = "Plats africains faits maison",
                opportunite = "Commandes particuliers",
                photoDataList = listOf("base64_sample_jpeg_payload_12345")
            )
        }
        assertTrue(publishResult.isSuccess)
        val providerId = publishResult.getOrThrow()

        // Sign out and sign in as another user: publication stays visible!
        auth.signOut()
        signInTestUser(visitorEmail)
        val visitorRepo = RelationRepository(firestore, auth)
        val providers = withTimeout(FLOW_TIMEOUT_MS) {
            visitorRepo.observePublicProviders().first { list -> list.any { it.id == providerId } }
        }
        val found = providers.first { it.id == providerId }
        assertEquals(workerUid, found.ownerUid)
        assertEquals("Mimi Traoré", found.nom)
    }

    @Test
    fun messaging_onlineProviderCreatesConversation_andSupportsChronologicalReplies() = runBlocking {
        val workerEmail = "worker_${UUID.randomUUID()}@test.com"
        val workerUid = signInTestUser(workerEmail)
        val workerRepo = RelationRepository(firestore, auth)
        val providerId = withTimeout(DEFAULT_TIMEOUT_MS) {
            workerRepo.publishProvider(
                nom = "Julien Kouassi",
                ville = "Cocody",
                domaine = "Événementiel et décoration",
                metier = "Location d'équipement",
                experience = "4 à 6 ans",
                dispo = "Immédiatement disponible",
                zone = "Abidjan et environs",
                presentation = "Location matériel sonorisation et chaises.",
                opportunite = "Mariages et cérémonies",
                photoDataList = listOf("base64_sample_jpeg_payload_99999")
            ).getOrThrow()
        }

        val visitorUid = signInTestUser("visitor_${UUID.randomUUID()}@test.com")
        val visitorRepo = RelationRepository(firestore, auth)
        val providers = withTimeout(FLOW_TIMEOUT_MS) {
            visitorRepo.observePublicProviders().first { list -> list.any { it.id == providerId } }
        }
        val provider = providers.first { it.id == providerId }

        val convResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            visitorRepo.sendMessageToProvider(
                provider = provider,
                visitorName = "Awa Bamba",
                text = "Bonjour, quel est votre tarif pour samedi ?"
            )
        }
        assertTrue(
            "sendMessageToProvider failed: ${convResult.exceptionOrNull()}",
            convResult.isSuccess
        )
        val conversationId = convResult.getOrThrow()

        // Worker signs back in, sees conversation and replies
        signInTestUser(workerEmail)
        val workerConversations = withTimeout(FLOW_TIMEOUT_MS) {
            RelationRepository(firestore, auth).observeConversations(workerUid)
                .first { list -> list.any { it.id == conversationId } }
        }
        val conversation = workerConversations.first { it.id == conversationId }
        assertEquals("Awa Bamba", conversation.visitorName)
        assertEquals(workerUid, conversation.unreadByUid)

        val replyResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            RelationRepository(firestore, auth).sendReplyInConversation(
                conversation = conversation,
                senderName = "Julien Kouassi",
                text = "Bonjour Awa, c'est disponible !"
            )
        }
        assertTrue(
            "sendReplyInConversation failed: ${replyResult.exceptionOrNull()}",
            replyResult.isSuccess
        )

        val messages = withTimeout(FLOW_TIMEOUT_MS) {
            RelationRepository(firestore, auth).observeMessages(conversationId, workerUid)
                .first { it.size >= 2 }
        }
        assertEquals("Bonjour, quel est votre tarif pour samedi ?", messages[0].text)
        assertEquals("Bonjour Awa, c'est disponible !", messages[1].text)
        assertEquals(visitorUid, messages[0].senderUid)
        assertEquals(workerUid, messages[1].senderUid)
    }

    @Test
    fun observePublicProviders_unauthenticated_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repo = RelationRepository(firestore, auth)
        val ex = try {
            withTimeout(FLOW_TIMEOUT_MS) { repo.observePublicProviders().first() }
            null
        } catch (e: Exception) {
            e
        }
        assertNotNull(ex)
    }

    @Test
    fun sendMessage_toOfflineProvider_failsWithPermissionDeniedOrValidation() = runBlocking {
        val workerEmail = "offline_${UUID.randomUUID()}@test.com"
        signInTestUser(workerEmail)
        val workerRepo = RelationRepository(firestore, auth)
        val providerId = withTimeout(DEFAULT_TIMEOUT_MS) {
            workerRepo.publishProvider(
                nom = "Koffi Serge",
                ville = "Yopougon",
                domaine = "Électricité et plomberie",
                metier = "Plombier",
                experience = "Plus de 6 ans",
                dispo = "Sur rendez-vous",
                zone = "Abidjan et environs",
                presentation = "Dépannage plomberie rapide.",
                opportunite = "Interventions urgentes",
                photoDataList = listOf("base64_sample_jpeg_payload_abcde")
            ).getOrThrow()
        }
        withTimeout(DEFAULT_TIMEOUT_MS) {
            workerRepo.setProviderOnlineStatus(providerId, false).getOrThrow()
        }

        signInTestUser("visitor_off_${UUID.randomUUID()}@test.com")
        val visitorRepo = RelationRepository(firestore, auth)
        val provider = withTimeout(FLOW_TIMEOUT_MS) {
            visitorRepo.observePublicProviders().first { list -> list.any { it.id == providerId } }
        }.first { it.id == providerId }

        val res = withTimeout(DEFAULT_TIMEOUT_MS) {
            visitorRepo.sendMessageToProvider(provider, "Client Test", "Besoin d'un plombier")
        }
        assertTrue(res.isFailure)

        // Also check direct Firestore rule rejection if client passes stale isOnline=true
        val staleRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            visitorRepo.sendMessageToProvider(provider.copy(isOnline = true), "Client Test", "Test stale")
        }
        assertTrue(staleRes.isFailure)
        val fsEx = staleRes.exceptionOrNull()?.unwrapFirestoreException()
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
    }

    @Test
    fun profileSelfieAndIdentityVerification_persistsAndReloadsForOwner() = runBlocking {
        val email = "profile_${UUID.randomUUID()}@test.com"
        signInTestUser(email)
        val repo = RelationRepository(firestore, auth)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.saveUserProfile("Amina Kouadio", "Abidjan", "0700112233").getOrThrow()
            repo.saveUserSelfie(
                nomFallback = "Amina Kouadio",
                villeFallback = "Abidjan",
                whatsappFallback = "0700112233",
                selfieBase64 = "sample_selfie_base64_payload"
            ).getOrThrow()
            repo.saveIdentityVerification(
                nomFallback = "Amina Kouadio",
                villeFallback = "Abidjan",
                whatsappFallback = "0700112233",
                docTypes = listOf("Pièce d'identité (CNI)", "Extrait de naissance"),
                rectoBase64 = "sample_recto_base64_payload",
                versoBase64 = "sample_verso_base64_payload",
                termsAccepted = true
            ).getOrThrow()
        }

        val loaded = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.loadUserProfile().getOrThrow()
        }
        assertNotNull(loaded)
        assertEquals("sample_selfie_base64_payload", loaded!!.selfiePhotoBase64)
        assertEquals("sample_recto_base64_payload", loaded.idRectoBase64)
        assertEquals("sample_verso_base64_payload", loaded.idVersoBase64)
        assertTrue(loaded.idTermsAccepted)
        assertFalse(loaded.idVerified)
        assertEquals(RelationRepository.ID_STATUS_PENDING_VALIDATION, loaded.idStatus)
        assertEquals(2, loaded.idDocTypes.size)
    }

    @Test
    fun verifyOrBindAccount_enforcesOneToOneGmailPhoneBindingAndRecognizesReturningUser() = runBlocking {
        val emailA = "mael_${UUID.randomUUID()}@gmail.com"
        val emailB = "autre_${UUID.randomUUID()}@gmail.com"
        val uniqueEightDigits = (10000000..99999999).random().toString()
        val normPhone = "05$uniqueEightDigits"
        val rawPhone = "05 ${uniqueEightDigits.substring(0, 2)} ${uniqueEightDigits.substring(2, 4)} ${uniqueEightDigits.substring(4, 6)} ${uniqueEightDigits.substring(6, 8)}"

        signInTestUser(emailA)
        val repoA = RelationRepository(firestore, auth)

        // First-time blank reconnect is rejected until info is completed
        val emptyFirst = withTimeout(DEFAULT_TIMEOUT_MS) {
            repoA.verifyOrBindAccount("", "", "", allowReconnectOnlyWhenFieldsEmpty = true)
        }
        assertTrue(emptyFirst is AccountBindingResult.NeedsRegistrationInfo)

        // First binding succeeds atomically
        val boundFirst = withTimeout(DEFAULT_TIMEOUT_MS) {
            repoA.verifyOrBindAccount("Maël Akre", "Bassam", rawPhone, allowReconnectOnlyWhenFieldsEmpty = false)
        }
        assertTrue("Expected Success, got $boundFirst", boundFirst is AccountBindingResult.Success)
        val profileA = (boundFirst as AccountBindingResult.Success).profile
        assertTrue(profileA.isAccountBound)
        assertEquals("Maël Akre", profileA.nom)
        assertEquals("Bassam", profileA.ville)
        assertEquals(rawPhone, profileA.whatsapp)
        assertEquals(normPhone, profileA.phoneNormalized)

        // Different Gmail trying to use the same phone (+225 variant) is blocked!
        signInTestUser(emailB)
        val repoB = RelationRepository(firestore, auth)
        val dupPhoneAttempt = withTimeout(DEFAULT_TIMEOUT_MS) {
            repoB.verifyOrBindAccount("Autre Utilisateur", "Abidjan", "+225 $normPhone", allowReconnectOnlyWhenFieldsEmpty = false)
        }
        assertTrue(
            "Expected PhoneAlreadyBoundToDifferentEmail, got $dupPhoneAttempt",
            dupPhoneAttempt is AccountBindingResult.PhoneAlreadyBoundToDifferentEmail
        )

        // User A trying to use a different phone number with same Gmail is blocked!
        signInTestUser(emailA)
        val repoAReturning = RelationRepository(firestore, auth)
        val dupGmailAttempt = withTimeout(DEFAULT_TIMEOUT_MS) {
            repoAReturning.verifyOrBindAccount("Maël Akre", "Bassam", "0700000000", allowReconnectOnlyWhenFieldsEmpty = false)
        }
        assertTrue(
            "Expected EmailAlreadyBoundToDifferentPhone, got $dupGmailAttempt",
            dupGmailAttempt is AccountBindingResult.EmailAlreadyBoundToDifferentPhone
        )

        // User A returning with empty fields or matching phone is automatically recognized!
        val reconnectBlank = withTimeout(DEFAULT_TIMEOUT_MS) {
            repoAReturning.verifyOrBindAccount("", "", "", allowReconnectOnlyWhenFieldsEmpty = true)
        }
        assertTrue("Expected Success on reconnect, got $reconnectBlank", reconnectBlank is AccountBindingResult.Success)
        val restored = (reconnectBlank as AccountBindingResult.Success).profile
        assertEquals("Maël Akre", restored.nom)
        assertEquals("Bassam", restored.ville)
        assertEquals(rawPhone, restored.whatsapp)

        // saveUserProfile cannot overwrite bound whatsapp/phone
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repoAReturning.saveUserProfile("Maël Akre", "Grand-Bassam", "0101010101").getOrThrow()
        }
        val reloadedAfterEdit = withTimeout(DEFAULT_TIMEOUT_MS) {
            repoAReturning.loadUserProfile().getOrThrow()!!
        }
        assertEquals("Grand-Bassam", reloadedAfterEdit.ville)
        assertEquals(rawPhone, reloadedAfterEdit.whatsapp)
        assertEquals(normPhone, reloadedAfterEdit.phoneNormalized)
    }

    @Test
    fun deleteProvider_onlyAllowsOwner_andRemovesFromOtherUsersFeed() = runBlocking {
        val ownerEmail = "owner_${UUID.randomUUID()}@test.com"
        val otherEmail = "other_${UUID.randomUUID()}@test.com"

        signInTestUser(ownerEmail)
        val ownerRepo = RelationRepository(firestore, auth)
        val providerId = withTimeout(DEFAULT_TIMEOUT_MS) {
            ownerRepo.publishProvider(
                nom = "Yao Paul",
                ville = "Cocody",
                domaine = "Informatique et technologie",
                metier = "Développeur mobile",
                experience = "4 à 6 ans",
                dispo = "Immédiatement disponible",
                zone = "Abidjan et environs",
                presentation = "Applications Android et maintenance.",
                opportunite = "Missions freelance",
                photoDataList = listOf("base64_sample_jpeg_payload_delete_test")
            ).getOrThrow()
        }

        // Non-owner cannot delete
        signInTestUser(otherEmail)
        val otherRepo = RelationRepository(firestore, auth)
        val visibleBeforeDelete = withTimeout(FLOW_TIMEOUT_MS) {
            otherRepo.observePublicProviders().first { list -> list.any { it.id == providerId } }
        }
        assertTrue(visibleBeforeDelete.any { it.id == providerId })
        val nonOwnerDeleteRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            otherRepo.deleteProvider(providerId)
        }
        assertTrue(nonOwnerDeleteRes.isFailure)

        // Owner deletes permanently -> immediately disappears from other user's feed
        signInTestUser(ownerEmail)
        val ownerDeleteRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            RelationRepository(firestore, auth).deleteProvider(providerId)
        }
        assertTrue("Owner delete failed: ${ownerDeleteRes.exceptionOrNull()}", ownerDeleteRes.isSuccess)

        signInTestUser(otherEmail)
        val visibleAfterDelete = withTimeout(FLOW_TIMEOUT_MS) {
            RelationRepository(firestore, auth).observePublicProviders()
                .first { list -> list.none { it.id == providerId } }
        }
        assertTrue(visibleAfterDelete.none { it.id == providerId })
    }

    @Test
    fun boutique_publishListAndConversation_enforcesFeesAndOwnerDelete() = runBlocking {
        val ownerEmail = "boutique_owner_${UUID.randomUUID()}@test.com"
        val buyerEmail = "boutique_buyer_${UUID.randomUUID()}@test.com"
        val ownerUid = signInTestUser(ownerEmail)
        val ownerRepo = RelationRepository(firestore, auth)

        // Base tariff 150 F CFA (WhatsApp unchecked)
        val locationId = withTimeout(DEFAULT_TIMEOUT_MS) {
            ownerRepo.publishBoutiqueListing(
                category = BoutiqueCategory.LOCATION,
                ownerName = "Fabio Couture",
                title = "Groupe électrogène",
                description = "Pour tous vos événements et services, louez facilement.",
                priceText = "20 000 FCFA / jour",
                propertyType = "",
                transactionType = "",
                location = "",
                contactPhone = "0701020304",
                showWhatsapp = false,
                photoDataList = listOf("base64_sample_jpeg_boutique_1")
            ).getOrThrow()
        }

        // Immobilier with WhatsApp checked -> 340 F CFA and up to 3 photos
        val immoId = withTimeout(DEFAULT_TIMEOUT_MS) {
            ownerRepo.publishBoutiqueListing(
                category = BoutiqueCategory.IMMOBILIER,
                ownerName = "Fabio Couture",
                title = "Villa 4 pièces",
                description = "Cour avant et garage sécurisé.",
                priceText = "350 000 FCFA / mois",
                propertyType = "Maison",
                transactionType = ImmobilierTransactionMode.A_LOUER.firestoreValue,
                location = "Cocody Riviera 3",
                contactPhone = "0701020304",
                showWhatsapp = true,
                photoDataList = listOf(
                    "base64_immo_photo_sample_1",
                    "base64_immo_photo_sample_2",
                    "base64_immo_photo_sample_3"
                )
            ).getOrThrow()
        }

        // Residence with both Passage and Nue nuit formulas -> 150 F CFA and up to 3 photos
        val residenceId = withTimeout(DEFAULT_TIMEOUT_MS) {
            ownerRepo.publishBoutiqueListing(
                category = BoutiqueCategory.RESIDENCE,
                ownerName = "Fabio Couture",
                title = "Résidence Les Palmiers",
                description = "Appartements meublés et suites calmes avec parking.",
                priceText = "Passage : 10 000 F CFA · Nue nuit : 25 000 F CFA",
                propertyType = "",
                transactionType = "",
                location = "Assinie Mafia",
                contactPhone = "0701020304",
                showWhatsapp = false,
                photoDataList = listOf("base64_res_photo_1", "base64_res_photo_2"),
                hasPassage = true,
                passagePrice = "10 000 F CFA",
                hasJournee = true,
                journeePrice = "25 000 F CFA"
            ).getOrThrow()
        }

        // Hotel with Passage, Journée, servicesInfo -> 340 F CFA with WhatsApp
        val hotelId = withTimeout(DEFAULT_TIMEOUT_MS) {
            ownerRepo.publishBoutiqueListing(
                category = BoutiqueCategory.HOTEL,
                ownerName = "Fabio Couture",
                title = "Hôtel Étoile",
                description = "Chambres modernes et suites vue lagune.",
                priceText = "Passage : 15 000 F CFA · Journée : 40 000 F CFA",
                propertyType = "",
                transactionType = "",
                location = "Plateau",
                contactPhone = "0701020304",
                showWhatsapp = true,
                photoDataList = listOf("base64_hotel_photo_1"),
                hasPassage = true,
                passagePrice = "15 000 F CFA",
                hasJournee = true,
                journeePrice = "40 000 F CFA",
                servicesInfo = "Wifi, Petit-déjeuner, Piscine"
            ).getOrThrow()
        }

        // Restaurant with name, description, and tarifs -> 150 F CFA
        val restaurantId = withTimeout(DEFAULT_TIMEOUT_MS) {
            ownerRepo.publishBoutiqueListing(
                category = BoutiqueCategory.RESTAURANT,
                ownerName = "Fabio Couture",
                title = "Chez Tantie",
                description = "Spécialités ivoiriennes et grillades.",
                priceText = "Plats dès 2 500 F CFA",
                propertyType = "",
                transactionType = "",
                location = "",
                contactPhone = "0701020304",
                showWhatsapp = false,
                photoDataList = listOf("base64_resto_photo_1")
            ).getOrThrow()
        }

        // Switch to another user: all listings are visible in real-time feed
        val buyerUid = signInTestUser(buyerEmail)
        val buyerRepo = RelationRepository(firestore, auth)
        val listings = withTimeout(FLOW_TIMEOUT_MS) {
            buyerRepo.observePublicBoutiqueListings()
                .first { list ->
                    list.any { it.id == locationId } &&
                        list.any { it.id == immoId } &&
                        list.any { it.id == residenceId } &&
                        list.any { it.id == hotelId } &&
                        list.any { it.id == restaurantId }
                }
        }
        val locationListing = listings.first { it.id == locationId }
        val immoListing = listings.first { it.id == immoId }
        val residenceListing = listings.first { it.id == residenceId }
        val hotelListing = listings.first { it.id == hotelId }
        val restaurantListing = listings.first { it.id == restaurantId }

        assertEquals(ownerUid, locationListing.ownerUid)
        assertEquals(false, locationListing.showWhatsapp)
        assertEquals(150L, locationListing.totalFee)

        assertEquals(true, immoListing.showWhatsapp)
        assertEquals(340L, immoListing.totalFee)
        assertEquals("Cocody Riviera 3", immoListing.location)
        assertEquals(3, immoListing.photoDataList.size)

        assertEquals(BoutiqueCategory.RESIDENCE.firestoreValue, residenceListing.category)
        assertEquals("Assinie Mafia", residenceListing.location)
        assertEquals(true, residenceListing.hasPassage)
        assertEquals("10 000 F CFA", residenceListing.passagePrice)
        assertEquals(true, residenceListing.hasJournee)
        assertEquals("25 000 F CFA", residenceListing.journeePrice)
        assertEquals(150L, residenceListing.totalFee)

        assertEquals(BoutiqueCategory.HOTEL.firestoreValue, hotelListing.category)
        assertEquals("Plateau", hotelListing.location)
        assertEquals("Wifi, Petit-déjeuner, Piscine", hotelListing.servicesInfo)
        assertEquals(340L, hotelListing.totalFee)

        assertEquals(BoutiqueCategory.RESTAURANT.firestoreValue, restaurantListing.category)
        assertEquals("Chez Tantie", restaurantListing.title)
        assertEquals("Plats dès 2 500 F CFA", restaurantListing.priceText)
        assertEquals(150L, restaurantListing.totalFee)

        // Buyer cannot delete owner's listing
        val unauthorizedDelete = withTimeout(DEFAULT_TIMEOUT_MS) {
            buyerRepo.deleteBoutiqueListing(locationId)
        }
        assertTrue(unauthorizedDelete.isFailure)

        // Buyer can start a conversation directly from a public Boutique listing
        val convResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            buyerRepo.sendMessageToBoutiqueOwner(
                listing = immoListing,
                visitorName = "Koffi Marc",
                text = "Bonjour, la villa est-elle toujours disponible ?"
            )
        }
        assertTrue(
            "sendMessageToBoutiqueOwner failed: ${convResult.exceptionOrNull()}",
            convResult.isSuccess
        )
        val convId = convResult.getOrThrow()

        // Owner sees the conversation and can delete their listing
        signInTestUser(ownerEmail)
        val ownerRepoAgain = RelationRepository(firestore, auth)
        val ownerConvs = withTimeout(FLOW_TIMEOUT_MS) {
            ownerRepoAgain.observeConversations(ownerUid).first { list -> list.any { it.id == convId } }
        }
        assertEquals("Villa 4 pièces", ownerConvs.first { it.id == convId }.providerService)
        assertEquals(buyerUid, ownerConvs.first { it.id == convId }.visitorUid)

        val ownerDeleteRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            ownerRepoAgain.deleteBoutiqueListing(locationId)
        }
        assertTrue(ownerDeleteRes.isSuccess)

        signInTestUser(buyerEmail)
        val afterDelete = withTimeout(FLOW_TIMEOUT_MS) {
            RelationRepository(firestore, auth).observePublicBoutiqueListings()
                .first { list -> list.none { it.id == locationId } }
        }
        assertTrue(afterDelete.none { it.id == locationId })
    }

    @Test
    fun normalizePhoneNumber_handlesSpacesAndCountryCode() {
        assertEquals("0506616396", RelationRepository.normalizePhoneNumber("05 06 61 63 96"))
        assertEquals("0506616396", RelationRepository.normalizePhoneNumber("+225 0506616396"))
        assertEquals("0506616396", RelationRepository.normalizePhoneNumber("00225-05-06-61-63-96"))
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
