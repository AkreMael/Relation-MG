package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrenchTextCorrectionHelperTest {

    @Test
    fun `proposes une chemise when user writes un chemise`() {
        val input = "Je vends un chemise blanche neuve."
        val suggestions = FrenchTextCorrectionHelper.analyzeText(input)
        assertTrue(suggestions.any { it.originalFragment == "un chemise" && it.suggestedFragment == "une chemise" })

        val fixed = FrenchTextCorrectionHelper.applySuggestion(input, suggestions.first { it.originalFragment == "un chemise" })
        assertEquals("Je vends une chemise blanche neuve.", fixed)
    }

    @Test
    fun `fixes masculine feminine determiners and preserves leading capitalization`() {
        val input = "Un chemise et une pantalon pour le maison"
        val suggestions = FrenchTextCorrectionHelper.analyzeText(input)
        val fixed = FrenchTextCorrectionHelper.applyAllSuggestions(input, suggestions)
        assertEquals("Une chemise et un pantalon pour la maison", fixed)
    }

    @Test
    fun `fixes plural agreements and elisions`() {
        val input = "Je propose des service de reparation a domicile tout les jours"
        val suggestions = FrenchTextCorrectionHelper.analyzeText(input, maxSuggestions = 6)
        val fixed = FrenchTextCorrectionHelper.applyAllSuggestions(input, suggestions)
        assertEquals("Je propose des services de réparation à domicile tous les jours", fixed)
    }

    @Test
    fun `fixes missing accents and common typos without altering meaning`() {
        val input = "Electricien qualifie avec bonne experience, tres disponible et serieux."
        val suggestions = FrenchTextCorrectionHelper.analyzeText(input, maxSuggestions = 10)
        val fixed = FrenchTextCorrectionHelper.applyAllSuggestions(input, suggestions)
        assertEquals("Électricien qualifié avec bonne expérience, très disponible et sérieux.", fixed)
    }

    @Test
    fun `handles single-letter typos via fuzzy dictionary while leaving valid text untouched`() {
        val typoInput = "Je suis disponble pour vos travaux d'infromatique."
        val typoSuggestions = FrenchTextCorrectionHelper.analyzeText(typoInput, maxSuggestions = 5)
        val typoFixed = FrenchTextCorrectionHelper.applyAllSuggestions(typoInput, typoSuggestions)
        assertEquals("Je suis disponible pour vos travaux d'informatique.", typoFixed)

        val cleanInput = "Je propose une chemise et un pantalon disponibles à Abidjan."
        assertTrue(FrenchTextCorrectionHelper.analyzeText(cleanInput).isEmpty())
    }

    @Test
    fun `does not modify urls or emails inside free text`() {
        val input = "Visitez https://electricien-abidjan.ci ou contactez electricien@gmail.com"
        val suggestions = FrenchTextCorrectionHelper.analyzeText(input)
        assertTrue(suggestions.none { it.originalFragment.contains("electricien") })
    }
}
