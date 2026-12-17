package com.example.data

import com.example.ui.PartnershipUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartnerSpaceResolverTest {

    @Test
    fun twoPartnerships_onlySecondActivated_returnsOnlySecondSpace() {
        val requests = listOf(
            PartnershipRequest(
                id = "p1",
                partnerId = "p1",
                ownerUid = "user1",
                activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                companyName = "Entreprise Alpha",
                city = "Abidjan",
                phone = "+2250101010101",
                status = PartnershipRequestStatus.ACCEPTEE.firestoreValue
            ),
            PartnershipRequest(
                id = "p2",
                partnerId = "p2",
                ownerUid = "user1",
                activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
                companyName = "Immo Prestige",
                city = "Grand-Bassam",
                phone = "+2250202020202",
                status = PartnershipRequestStatus.ACCEPTEE.firestoreValue
            )
        )
        val spaces = listOf(
            PartnerSpace(
                id = "p1",
                partnerId = "p1",
                ownerUid = "user1",
                activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                companyName = "Entreprise Alpha",
                spaceEnabled = false
            ),
            PartnerSpace(
                id = "p2",
                partnerId = "p2",
                ownerUid = "user1",
                activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
                companyName = "Immo Prestige",
                spaceEnabled = true
            )
        )
        val profiles = listOf(
            PartnerPublicProfile(
                id = "p1",
                partnerId = "p1",
                ownerUid = "user1",
                activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                companyName = "Entreprise Alpha",
                city = "Abidjan",
                publicPhone = "+2250101010101",
                spaceEnabled = false
            ),
            PartnerPublicProfile(
                id = "p2",
                partnerId = "p2",
                ownerUid = "user1",
                activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
                companyName = "Immo Prestige",
                city = "Grand-Bassam",
                publicPhone = "+2250202020202",
                spaceEnabled = true
            )
        )

        val activated = PartnerSpaceResolver.resolveActivatedSpaces(
            requests = requests,
            publicProfiles = profiles,
            spaces = spaces,
            currentUserId = "user1"
        )

        assertEquals(1, activated.size)
        assertEquals("p2", activated.first().partnerId)
        assertEquals("Immo Prestige", activated.first().publicProfile.companyName)
        assertEquals(PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue, activated.first().publicProfile.activityType)
        assertEquals("Grand-Bassam", activated.first().publicProfile.city)
        assertEquals("+2250202020202", activated.first().publicProfile.publicPhone)
    }

    @Test
    fun twoPartnerships_bothActivated_returnsBothSpacesWithOwnInfo() {
        val spaces = listOf(
            PartnerSpace(
                id = "p1",
                partnerId = "p1",
                ownerUid = "user1",
                activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                companyName = "Entreprise Alpha",
                spaceEnabled = true
            ),
            PartnerSpace(
                id = "p2",
                partnerId = "p2",
                ownerUid = "user1",
                activityType = PartnerActivityType.AGENCE_AUTOMOBILE.firestoreValue,
                companyName = "Auto Ivoire",
                spaceEnabled = true
            )
        )
        val profiles = listOf(
            PartnerPublicProfile(
                id = "p1",
                partnerId = "p1",
                ownerUid = "user1",
                activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                companyName = "Entreprise Alpha",
                city = "Abidjan",
                publicPhone = "+2250101010101",
                spaceEnabled = true
            ),
            PartnerPublicProfile(
                id = "p2",
                partnerId = "p2",
                ownerUid = "user1",
                activityType = PartnerActivityType.AGENCE_AUTOMOBILE.firestoreValue,
                companyName = "Auto Ivoire",
                city = "Bouaké",
                publicPhone = "+2250303030303",
                spaceEnabled = true
            )
        )

        val activated = PartnerSpaceResolver.resolveActivatedSpaces(
            requests = emptyList(),
            publicProfiles = profiles,
            spaces = spaces,
            currentUserId = "user1"
        )

        assertEquals(2, activated.size)
        assertEquals(listOf("p1", "p2"), activated.map { it.partnerId })
        assertEquals("Entreprise Alpha", activated[0].publicProfile.companyName)
        assertEquals("Auto Ivoire", activated[1].publicProfile.companyName)
        assertEquals(PartnerActivityType.AGENCE_AUTOMOBILE.firestoreValue, activated[1].publicProfile.activityType)
        assertEquals("Bouaké", activated[1].publicProfile.city)
    }

    @Test
    fun activatedSpaceWithoutPublicProfileDoc_synthesizesProfileFromSpaceAndRequest() {
        val requests = listOf(
            PartnershipRequest(
                id = "p1",
                partnerId = "p1",
                ownerUid = "user1",
                activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
                companyName = "Habitat Plus",
                city = "Yamoussoukro",
                phone = "+2250505050505"
            )
        )
        val spaces = listOf(
            PartnerSpace(
                id = "p1",
                partnerId = "p1",
                ownerUid = "user1",
                activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
                companyName = "Habitat Plus",
                spaceEnabled = true
            )
        )

        val activated = PartnerSpaceResolver.resolveActivatedSpaces(
            requests = requests,
            publicProfiles = emptyList(),
            spaces = spaces,
            currentUserId = "user1"
        )

        assertEquals(1, activated.size)
        assertTrue(activated.first().isActivated)
        assertEquals("Habitat Plus", activated.first().publicProfile.companyName)
        assertEquals("Yamoussoukro", activated.first().publicProfile.city)
        assertEquals("+2250505050505", activated.first().publicProfile.publicPhone)
    }

    @Test
    fun currentPublicationFeeCfa_usesSelectedSpaceActivityTypeConfig() {
        val configs = mapOf(
            PartnerActivityType.ENTREPRISE to PartnershipFormConfig(
                activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
                publicationFeeCfa = 150L
            ),
            PartnerActivityType.AGENCE_IMMOBILIERE to PartnershipFormConfig(
                activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
                publicationFeeCfa = 350L
            )
        )
        val state = PartnershipUiState(
            selectedActivityType = PartnerActivityType.ENTREPRISE,
            pubIncludeWhatsapp = true
        )

        assertEquals(
            350L + PartnershipFormConfig.PUBLICATION_WHATSAPP_EXTRA_CFA,
            state.currentPublicationFeeCfa(configs, PartnerActivityType.AGENCE_IMMOBILIERE)
        )
    }
}
