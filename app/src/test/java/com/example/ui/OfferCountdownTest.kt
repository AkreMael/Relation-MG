package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfferCountdownTest {

    @Test
    fun formatCountdown_formatsDaysHoursMinutesWithColonSpaces() {
        val target = 1_000_000_000_000L

        val validRemainingMillis = ((109L * 24L + 14L) * 60L + 36L) * 60_000L
        val formatted = OfferCountdownCalculator.formatCountdown(
            nowMillis = target - validRemainingMillis,
            targetMillis = target
        )
        assertEquals("109 : 14 : 36", formatted)

        // Sub-10 values are zero-padded
        val shortRemainingMillis = ((3L * 24L + 5L) * 60L + 7L) * 60_000L
        val shortFormatted = OfferCountdownCalculator.formatCountdown(
            nowMillis = target - shortRemainingMillis,
            targetMillis = target
        )
        assertEquals("03 : 05 : 07", shortFormatted)
    }

    @Test
    fun formatCountdown_returnsNullAtOrPastExpiration() {
        val exp = OfferCountdownCalculator.OFFER_EXPIRATION_UTC_MILLIS
        assertNull(OfferCountdownCalculator.formatCountdown(nowMillis = exp, targetMillis = exp))
        assertNull(OfferCountdownCalculator.formatCountdown(nowMillis = exp + 10_000L, targetMillis = exp))
    }
}
