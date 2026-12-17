package com.example.data

import com.example.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppMenuImageModelsTest {

    @Test
    fun menuImageSlot_coversAllFourMenuSectionsWithSixSlots() {
        assertEquals(6, MenuImageSlot.entries.size)
        val coverSlots = MenuImageSlot.entries.filter { it.sectionOrder == 1 }
        assertEquals(listOf(MenuImageSlot.COVER_1, MenuImageSlot.COVER_2, MenuImageSlot.COVER_3), coverSlots)
        assertEquals(R.drawable.hero_banner_1, MenuImageSlot.COVER_1.defaultDrawableRes)
        assertEquals(R.drawable.hero_banner_2, MenuImageSlot.COVER_2.defaultDrawableRes)
        assertEquals(R.drawable.hero_banner_3, MenuImageSlot.COVER_3.defaultDrawableRes)
        assertEquals(R.drawable.banner_apercu, MenuImageSlot.PROVIDERS_BANNER.defaultDrawableRes)
        assertEquals(R.drawable.offer_promo, MenuImageSlot.SPECIAL_OFFER.defaultDrawableRes)
        assertEquals(R.drawable.banner_professional_study, MenuImageSlot.PROFESSIONAL_STUDY.defaultDrawableRes)
    }

    @Test
    fun fromSlotId_resolvesValidIdsAndRejectsUnknownIds() {
        assertEquals(MenuImageSlot.COVER_1, MenuImageSlot.fromSlotId("cover_1"))
        assertEquals(MenuImageSlot.COVER_2, MenuImageSlot.fromSlotId("cover_2"))
        assertEquals(MenuImageSlot.COVER_3, MenuImageSlot.fromSlotId("cover_3"))
        assertEquals(MenuImageSlot.PROVIDERS_BANNER, MenuImageSlot.fromSlotId("providers_banner"))
        assertEquals(MenuImageSlot.SPECIAL_OFFER, MenuImageSlot.fromSlotId("special_offer"))
        assertEquals(MenuImageSlot.PROFESSIONAL_STUDY, MenuImageSlot.fromSlotId("professional_study"))
        assertNull(MenuImageSlot.fromSlotId("unknown_slot"))
        assertNull(MenuImageSlot.fromSlotId(""))
    }

    @Test
    fun uiState_keepsSavedAndDraftSeparatedUntilConfirmed() {
        val state = AppMenuImagesUiState(
            savedImagesBySlot = mapOf(
                MenuImageSlot.COVER_1 to "savedBase64Data",
                MenuImageSlot.SPECIAL_OFFER to "   "
            ),
            draftImagesBySlot = mapOf(
                MenuImageSlot.COVER_1 to "draftPreviewData",
                MenuImageSlot.PROVIDERS_BANNER to ""
            )
        )

        assertEquals("savedBase64Data", state.savedBase64For(MenuImageSlot.COVER_1))
        assertEquals("draftPreviewData", state.draftBase64For(MenuImageSlot.COVER_1))
        // Effective image rendered on HomeScreen must remain the saved one, never the uncommitted draft
        assertEquals("savedBase64Data", state.effectiveBase64For(MenuImageSlot.COVER_1))
        // Blank entries must be treated as absent so default drawable is used
        assertNull(state.savedBase64For(MenuImageSlot.SPECIAL_OFFER))
        assertNull(state.draftBase64For(MenuImageSlot.PROVIDERS_BANNER))
        assertNull(state.effectiveBase64For(MenuImageSlot.PROFESSIONAL_STUDY))
    }
}
