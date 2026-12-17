package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IvorianCityCatalogTest {

    @Test
    fun `catalog contains required Ivorian cities with no duplicates`() {
        val all = IvorianCityCatalog.allCities
        val required = listOf("Abidjan", "Yopougon", "Cocody", "Bouaké", "Daloa", "San-Pédro", "Korhogo")
        required.forEach { city ->
            assertTrue("Expected $city in catalog", city in all)
        }
        val normalizedKeys = all.map { IvorianCityCatalog.normalizeForSearch(it) }
        assertEquals(normalizedKeys.size, normalizedKeys.distinct().size)
    }

    @Test
    fun `suggestCities matches from one letter and prioritizes prefix`() {
        val aMatches = IvorianCityCatalog.suggestCities("a")
        assertTrue(aMatches.isNotEmpty())
        assertTrue("Abidjan" in aMatches)
        assertTrue("Abobo" in aMatches)

        val yopMatches = IvorianCityCatalog.suggestCities("yop")
        assertEquals("Yopougon", yopMatches.first())

        val cocMatches = IvorianCityCatalog.suggestCities("co")
        assertTrue("Cocody" in cocMatches)
    }

    @Test
    fun `suggestCities handles missing accents and hyphens`() {
        val bouakeMatches = IvorianCityCatalog.suggestCities("bouake")
        assertEquals(listOf("Bouaké"), bouakeMatches)

        val sanPedroMatches = IvorianCityCatalog.suggestCities("san pedro")
        assertEquals("San-Pédro", sanPedroMatches.first())

        val korhogoMatches = IvorianCityCatalog.suggestCities("kor")
        assertEquals("Korhogo", korhogoMatches.first())
    }

    @Test
    fun `suggestCities returns empty for blank query or unknown manual city`() {
        assertTrue(IvorianCityCatalog.suggestCities("").isEmpty())
        assertTrue(IvorianCityCatalog.suggestCities("   ").isEmpty())
        val manual = IvorianCityCatalog.suggestCities("MonVillageInconnu123")
        assertTrue(manual.isEmpty())
        assertEquals("MonVillageInconnu123", IvorianCityCatalog.canonicalOrManual("MonVillageInconnu123"))
    }

    @Test
    fun `suggestCities suppresses dropdown when exact canonical city already entered`() {
        assertFalse("Yopougon" in IvorianCityCatalog.suggestCities("Yopougon"))
        assertTrue(IvorianCityCatalog.suggestCities("Bouaké").isEmpty())
    }

    @Test
    fun `isCityFieldSpec detects partnership city fields accurately`() {
        assertTrue(IvorianCityCatalog.isCityFieldSpec("city", "city", "Ville / Zone principale"))
        assertTrue(IvorianCityCatalog.isCityFieldSpec("ville_agence", "", "Ville"))
        assertFalse(IvorianCityCatalog.isCityFieldSpec("publicDescription", "publicDescription", "Présentation publique"))
    }
}
