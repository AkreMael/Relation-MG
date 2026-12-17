package com.example.ui

import com.example.data.ModerationStatus
import com.example.data.ServiceProvider
import com.example.data.WorkerProviderTargetType
import com.example.data.formatPublicationWhatsappShareMessage
import com.example.data.normalizeWhatsappInternationalDigits
import com.example.data.toBoostPayload
import com.example.data.toWhatsappSharePayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RelativeWhatsappUnitTest {

    @Test
    fun relativeFormState_resolvesEnteredRelativeNumber_orAccountNumber() {
        val baseState = FormUiState(
            nom = "Compte Propriétaire",
            ville = "Abidjan",
            whatsapp = "+2250500112233",
            workerListingTarget = WorkerListingTarget.RELATIVE,
            workerRelativeWhatsapp = "+2250102030405",
            includeWhatsapp = true,
            relativeWhatsappSource = RelativeWhatsappSource.MY_NUMBER,
            relativeWhatsappCustomNumber = "0708091011"
        )
        assertEquals("+2250500112233", baseState.resolvedWorkerWhatsappAndCallPhone)

        val relativeSelected = baseState.copy(
            relativeWhatsappSource = RelativeWhatsappSource.RELATIVE_NUMBER
        )
        assertEquals("+2250708091011", relativeSelected.resolvedWorkerWhatsappAndCallPhone)

        val withPrefixInput = baseState.copy(
            relativeWhatsappSource = RelativeWhatsappSource.RELATIVE_NUMBER,
            relativeWhatsappCustomNumber = extractIvorianLocalDigits("+225 07 01 02 03 04")
        )
        assertEquals("+2250701020304", withPrefixInput.resolvedWorkerWhatsappAndCallPhone)
    }

    @Test
    fun serviceProvider_prefersExplicitWhatsappNumber_andPreparesShareAndBoostPayloads() {
        val relativeProvider = ServiceProvider(
            id = "prov_rel_1",
            ownerUid = "owner_1",
            targetType = WorkerProviderTargetType.RELATIVE,
            nom = "Kouassi Ange",
            ville = "Bouaké",
            domaine = "Couture et mode",
            metier = "Couturière",
            experience = "4 ans",
            dispo = "Temps plein",
            zone = "Bouaké et environs",
            presentation = "Confection sur mesure.",
            opportunite = "Commandes rapides",
            contactPhone = "+2250102030405",
            ownerPhone = "+2250500112233",
            whatsappNumber = "+2250708091011",
            whatsappSource = RelativeWhatsappSource.RELATIVE_NUMBER.name,
            showWhatsapp = true,
            photoDataList = listOf("base64_main_image", "base64_second_image"),
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            isOnline = true
        )

        assertEquals("+2250708091011", relativeProvider.resolvedWhatsappPhone())

        val sharePayload = relativeProvider.toWhatsappSharePayload()
        assertEquals("+2250708091011", sharePayload.phone)
        assertEquals("base64_main_image", sharePayload.firstImageBase64)
        assertEquals("2250708091011", normalizeWhatsappInternationalDigits(sharePayload.phone))

        val message = formatPublicationWhatsappShareMessage(context = null, payload = sharePayload)
        assertTrue(message.contains("Kouassi Ange"))
        assertTrue(message.contains("Couturière"))
        assertTrue(message.contains("Bouaké"))
        assertTrue(message.contains("Confection sur mesure."))

        val boostPayload = relativeProvider.toBoostPayload()
        assertEquals("+2250708091011", boostPayload.phone)

        val myNumberProvider = relativeProvider.copy(
            whatsappNumber = "+2250500112233",
            whatsappSource = RelativeWhatsappSource.MY_NUMBER.name
        )
        assertEquals("+2250500112233", myNumberProvider.resolvedWhatsappPhone())
        assertEquals("2250500112233", normalizeWhatsappInternationalDigits(myNumberProvider.toWhatsappSharePayload().phone))

        val legacyProvider = relativeProvider.copy(
            whatsappNumber = "",
            whatsappSource = ""
        )
        assertEquals("+2250500112233", legacyProvider.resolvedWhatsappPhone())
    }
}
