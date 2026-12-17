package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MenuImageSlot(
    val slotId: String,
    val sectionOrder: Int,
    @DrawableRes val defaultDrawableRes: Int
) {
    COVER_1(
        slotId = "cover_1",
        sectionOrder = 1,
        defaultDrawableRes = R.drawable.hero_banner_1
    ),
    COVER_2(
        slotId = "cover_2",
        sectionOrder = 1,
        defaultDrawableRes = R.drawable.hero_banner_2
    ),
    COVER_3(
        slotId = "cover_3",
        sectionOrder = 1,
        defaultDrawableRes = R.drawable.hero_banner_3
    ),
    PROVIDERS_BANNER(
        slotId = "providers_banner",
        sectionOrder = 2,
        defaultDrawableRes = R.drawable.banner_apercu
    ),
    SPECIAL_OFFER(
        slotId = "special_offer",
        sectionOrder = 3,
        defaultDrawableRes = R.drawable.offer_promo
    ),
    PROFESSIONAL_STUDY(
        slotId = "professional_study",
        sectionOrder = 4,
        defaultDrawableRes = R.drawable.banner_professional_study
    );

    companion object {
        fun fromSlotId(slotId: String): MenuImageSlot? =
            entries.firstOrNull { it.slotId == slotId }
    }
}

@Keep
@IgnoreExtraProperties
data class AppMenuImageDoc(
    @DocumentId val id: String = "",
    val slotId: String = "",
    val imageBase64: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AppMenuImagesUiState(
    val savedImagesBySlot: Map<MenuImageSlot, String> = emptyMap(),
    val draftImagesBySlot: Map<MenuImageSlot, String> = emptyMap(),
    val compressingSlot: MenuImageSlot? = null,
    val savingSlot: MenuImageSlot? = null,
    val resettingSlot: MenuImageSlot? = null,
    val errorMessage: String? = null
) {
    fun savedBase64For(slot: MenuImageSlot): String? =
        savedImagesBySlot[slot]?.takeIf { it.isNotBlank() }

    fun draftBase64For(slot: MenuImageSlot): String? =
        draftImagesBySlot[slot]?.takeIf { it.isNotBlank() }

    fun effectiveBase64For(slot: MenuImageSlot): String? =
        savedBase64For(slot)
}
