package com.example.data

import com.example.ui.BoostContactSource
import com.example.ui.BoostRequestFormState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoostModificationLogicTest {

    @Test
    fun boostPlatforms_includeFiveOfficialPlatforms_withWhatsAppReplacingOther() {
        val platforms = BoostAdPlatform.entries
        assertEquals(5, platforms.size)
        assertEquals(
            listOf(
                BoostAdPlatform.FACEBOOK,
                BoostAdPlatform.INSTAGRAM,
                BoostAdPlatform.TIKTOK,
                BoostAdPlatform.GOOGLE_ADS,
                BoostAdPlatform.WHATSAPP
            ),
            platforms
        )
        assertEquals("WhatsApp", BoostAdPlatform.WHATSAPP.displayLabel)
        assertEquals("https://business.whatsapp.com/", BoostAdPlatform.WHATSAPP.officialAdUrl)
        assertEquals(BoostAdPlatform.WHATSAPP, BoostAdPlatform.fromName("WHATSAPP"))
        assertEquals(BoostAdPlatform.WHATSAPP, BoostAdPlatform.fromName("OTHER_PLATFORMS"))
        assertFalse(platforms.any { it.name == "OTHER_PLATFORMS" })
    }

    @Test
    fun boostDurations_enforceInteractiveSliderTariffsAndOneMonthMaxCap() {
        val durations = BoostDurationOption.entries
        assertEquals(4, durations.size)
        assertEquals(200, BoostDurationOption.THREE_DAYS.priceCfa)
        assertEquals(450, BoostDurationOption.ONE_WEEK.priceCfa)
        assertEquals(800, BoostDurationOption.TWO_WEEKS.priceCfa)
        assertEquals(1500, BoostDurationOption.ONE_MONTH.priceCfa)
        assertEquals(1500, BoostDurationOption.MAX_PRICE_CFA)
        assertTrue(durations.all { it.priceCfa <= 1500 })

        assertEquals(BoostDurationOption.THREE_DAYS, BoostDurationOption.fromIndex(-2))
        assertEquals(BoostDurationOption.THREE_DAYS, BoostDurationOption.fromIndex(0))
        assertEquals(BoostDurationOption.ONE_WEEK, BoostDurationOption.fromIndex(1))
        assertEquals(BoostDurationOption.TWO_WEEKS, BoostDurationOption.fromIndex(2))
        assertEquals(BoostDurationOption.ONE_MONTH, BoostDurationOption.fromIndex(3))
        assertEquals(BoostDurationOption.ONE_MONTH, BoostDurationOption.fromIndex(99))
        assertEquals(BoostDurationOption.ONE_MONTH, BoostDurationOption.fromFirestore("1_AN"))

        val formState = BoostRequestFormState(
            selectedPlatform = BoostAdPlatform.WHATSAPP,
            selectedDuration = BoostDurationOption.ONE_MONTH,
            contactSource = BoostContactSource.MY_NUMBER
        )
        assertEquals(1500, formState.priceCfa)
    }

    @Test
    fun formatAdminBoostFullInfo_includesAllPublicationAndCampaignDetails() {
        val req = BoostRequestDoc(
            boostId = "boost_1",
            userName = "Koffi Marc",
            userAccountPhone = "0701020304",
            publicationTitle = "Villa Riviera",
            publicationType = PublicationBoostSourceType.BOUTIQUE,
            publicationCategory = "Immobilier",
            publicationDescription = "Belle villa 4 pièces avec piscine et jardin.",
            publicationPriceText = "120 000 000 F CFA",
            publicationLocation = "Cocody Riviera",
            publicationDetails = listOf("Type de bien : Villa", "Annonceur : Koffi Marc"),
            platform = BoostAdPlatform.WHATSAPP.name,
            durationKey = BoostDurationOption.TWO_WEEKS.firestoreValue,
            durationLabel = BoostDurationOption.TWO_WEEKS.shortLabel,
            priceCfa = 800L,
            contactPhone = "+2250701020304",
            websiteUrl = "https://agence.ci/villa",
            hasVideo = true,
            videoFileName = "visite.mp4",
            videoSizeBytes = 20480L,
            paymentMethod = "WALLET",
            paymentStatus = BoostPaymentStatus.CONFIRME,
            waveReference = "paydebit_123",
            status = BoostRequestStatus.EN_ATTENTE_ADMIN
        )

        val formatted = formatAdminBoostFullInfo(req)
        assertTrue(formatted.contains("Villa Riviera"))
        assertTrue(formatted.contains("Belle villa 4 pièces avec piscine et jardin."))
        assertTrue(formatted.contains("Type de bien : Villa"))
        assertTrue(formatted.contains("WhatsApp"))
        assertTrue(formatted.contains("2 semaines"))
        assertTrue(formatted.contains("800 F CFA"))
        assertTrue(formatted.contains("+2250701020304"))
        assertTrue(formatted.contains("https://agence.ci/villa"))
        assertTrue(formatted.contains("visite.mp4"))
        assertTrue(formatted.contains("Koffi Marc"))
    }
}
