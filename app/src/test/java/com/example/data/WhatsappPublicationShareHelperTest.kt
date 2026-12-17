package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsappPublicationShareHelperTest {

    @Test
    fun normalizeWhatsappInternationalDigits_handlesIvorianInternationalAndLegacyMultiNumbers() {
        assertEquals("2250708091011", normalizeWhatsappInternationalDigits("0708091011"))
        assertEquals("2250708091011", normalizeWhatsappInternationalDigits("+225 07 08 09 10 11"))
        assertEquals("2250708091011", normalizeWhatsappInternationalDigits("00225 0708091011"))
        assertEquals("33612345678", normalizeWhatsappInternationalDigits("+33 6 12 34 56 78"))
        assertEquals("2250708091011", normalizeWhatsappInternationalDigits("0708091011 / 0506070809"))
        assertEquals("2250506070809", normalizeWhatsappInternationalDigits("abc / 05-06-07-08-09, 0102030405"))
        assertNull(normalizeWhatsappInternationalDigits("12345"))
        assertNull(normalizeWhatsappInternationalDigits(""))
    }

    @Test
    fun truncateWhatsappPrefillMessage_capsLongMessagesCleanly() {
        val shortMsg = "Bonjour RELATION MG"
        assertEquals(shortMsg, truncateWhatsappPrefillMessage(shortMsg, maxLength = 1500))

        val longMsg = "A".repeat(1700)
        val truncated = truncateWhatsappPrefillMessage(longMsg, maxLength = 1500)
        assertEquals(1500, truncated.length)
        assertTrue(truncated.endsWith("..."))
    }

    @Test
    fun allPublicationCategories_resolveCorrectPhoneDetailsAndMainImage() {
        // 1. BoutiqueListing (Residence)
        val boutiqueListing = BoutiqueListing(
            id = "b1",
            ownerName = "Awa Koné",
            category = BoutiqueCategory.RESIDENCE.firestoreValue,
            title = "Résidence Palmier",
            propertyType = "Studio meublé",
            priceText = "35000",
            hasPassage = true,
            passagePrice = "10000",
            hasJournee = true,
            journeePrice = "30000",
            location = "Abidjan Riviera 2",
            description = "Calme et sécurisée.",
            servicesInfo = "Wi-Fi, Climatisation",
            contactPhone = "0701020304",
            photoDataList = listOf("img_boutique_main", "img_boutique_2")
        )
        val boutiquePayload = boutiqueListing.toWhatsappSharePayload("Résidence meublée")
        assertEquals("0701020304", boutiquePayload.phone)
        assertEquals("img_boutique_main", boutiquePayload.firstImageBase64)
        val boutiqueMsg = formatPublicationWhatsappShareMessage(payload = boutiquePayload)
        assertTrue(boutiqueMsg.contains("Résidence Palmier"))
        assertTrue(boutiqueMsg.contains("35000 CFA"))
        assertTrue(boutiqueMsg.contains("0701020304"))
        assertTrue(boutiqueMsg.contains("Abidjan Riviera 2"))
        assertTrue(boutiqueMsg.contains("Calme et sécurisée."))

        // 2. ServiceProvider (legacy RELATIVE_NUMBER without whatsappNumber -> uses contactPhone)
        val legacyRelative = ServiceProvider(
            id = "sp_rel",
            nom = "Bamba Salif",
            domaine = "Bâtiment",
            metier = "Électricien",
            ville = "Bouaké",
            presentation = "Dépannage rapide 24h/24.",
            contactPhone = "+2250799887766",
            ownerPhone = "+2250111223344",
            whatsappNumber = "",
            whatsappSource = "RELATIVE_NUMBER",
            photoDataList = listOf("img_provider_main")
        )
        val providerPayload = legacyRelative.toWhatsappSharePayload()
        assertEquals("+2250799887766", providerPayload.phone)
        assertEquals("img_provider_main", providerPayload.firstImageBase64)
        val providerMsg = formatPublicationWhatsappShareMessage(payload = providerPayload)
        assertTrue(providerMsg.contains("Électricien"))
        assertTrue(providerMsg.contains("Bamba Salif"))
        assertTrue(providerMsg.contains("+2250799887766"))
        assertTrue(providerMsg.contains("Dépannage rapide 24h/24."))

        // 3. ProfessionalStudyProfile (prefers explicit phoneWhatsapp over ownerPhone)
        val study = ProfessionalStudyProfile(
            id = "st1",
            fullName = "Kouamé Yann",
            studyField = "Génie Civil",
            institution = "INP-HB",
            educationLevel = "Master 2",
            city = "Yamoussoukro",
            phoneWhatsapp = "0544556677",
            ownerPhone = "0100112233",
            description = "Disponible pour stage.",
            photoBase64 = "img_study_main"
        )
        val studyPayload = study.toWhatsappSharePayload()
        assertEquals("0544556677", studyPayload.phone)
        assertEquals("img_study_main", studyPayload.firstImageBase64)
        val studyMsg = formatPublicationWhatsappShareMessage(payload = studyPayload)
        assertTrue(studyMsg.contains("Génie Civil"))
        assertTrue(studyMsg.contains("0544556677"))
        assertTrue(studyMsg.contains("Disponible pour stage."))

        // 4. PartnerPublication (prefers explicit publication contactPhone over ownerPhone & fallbackPhone)
        val partnerPub = PartnerPublication(
            id = "pp1",
            companyName = "Babi Motors",
            categoryTag = "Location Auto",
            title = "SUV 4x4 Confort",
            description = "Véhicule récent avec chauffeur.",
            hasPrice = true,
            priceText = "45000",
            city = "Plateau",
            contactPhone = "0788776655",
            ownerPhone = "0102030405",
            photoDataList = listOf("img_partner_pub_main")
        )
        val partnerPubPayload = partnerPub.toWhatsappSharePayload(fallbackPhone = "0500000000")
        assertEquals("0788776655", partnerPubPayload.phone)
        assertEquals("img_partner_pub_main", partnerPubPayload.firstImageBase64)
        val partnerPubMsg = formatPublicationWhatsappShareMessage(payload = partnerPubPayload)
        assertTrue(partnerPubMsg.contains("SUV 4x4 Confort"))
        assertTrue(partnerPubMsg.contains("45000 CFA"))
        assertTrue(partnerPubMsg.contains("0788776655"))

        // 5. PartnerPublicProfile
        val partnerProfile = PartnerPublicProfile(
            id = "prof1",
            companyName = "Ivoire Tech",
            activityLabel = "Services numériques",
            city = "Cocody",
            publicPhone = "0711223344",
            publicDescription = "Création d'applications.",
            logoBase64 = "img_partner_logo"
        )
        val profilePayload = partnerProfile.toWhatsappSharePayload()
        assertEquals("0711223344", profilePayload.phone)
        assertEquals("img_partner_logo", profilePayload.firstImageBase64)
        val profileMsg = formatPublicationWhatsappShareMessage(payload = profilePayload)
        assertTrue(profileMsg.contains("Ivoire Tech"))
        assertTrue(profileMsg.contains("0711223344"))
        assertTrue(profileMsg.contains("Création d'applications."))
    }
}
