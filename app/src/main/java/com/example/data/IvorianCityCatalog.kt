package com.example.data

import java.text.Normalizer
import java.util.Locale

/**
 * Deduplicated catalog of Côte d'Ivoire cities and Abidjan communes with
 * accent-insensitive prefix and substring matching for all city input fields.
 */
object IvorianCityCatalog {

    private val rawCities: List<String> = listOf(
        // Major economic hubs & Abidjan communes first
        "Abidjan",
        "Yopougon",
        "Cocody",
        "Bouaké",
        "Daloa",
        "San-Pédro",
        "Korhogo",
        "Yamoussoukro",
        "Abobo",
        "Adjamé",
        "Attécoubé",
        "Koumassi",
        "Marcory",
        "Plateau",
        "Port-Bouët",
        "Treichville",
        "Bingerville",
        "Anyama",
        "Songon",
        // Regional capitals & major cities across Côte d'Ivoire
        "Man",
        "Gagnoa",
        "Divo",
        "Abengourou",
        "Grand-Bassam",
        "Bondoukou",
        "Soubré",
        "Agboville",
        "Aboisso",
        "Adzopé",
        "Dabou",
        "Odienné",
        "Séguéla",
        "Ferkessédougou",
        "Bouaflé",
        "Issia",
        "Sinfra",
        "Guiglo",
        "Duékoué",
        "Toumodi",
        "Dimbokro",
        "Daoukro",
        "Bongouanou",
        "Katiola",
        "Sassandra",
        "Tabou",
        "Lakota",
        "Oumé",
        "Tiassalé",
        "Danané",
        "Boundiali",
        "Tingréla",
        "Bouna",
        "Tanda",
        "Agnibilékrou",
        "Jacqueville",
        "Bonoua",
        "Alépé",
        "Akoupé",
        "Arrah",
        "Biankouma",
        "Bloléquin",
        "Bocanda",
        "Béoumi",
        "Didiévi",
        "Dikodougou",
        "Doropo",
        "Fresco",
        "Grand-Lahou",
        "Guéyo",
        "Guitry",
        "Hiré",
        "Kani",
        "Kong",
        "Kounahiri",
        "Kouto",
        "Mankono",
        "M'Bahiakro",
        "Méagui",
        "Minignan",
        "N'Douci",
        "Niakaramandougou",
        "Ouangolodougou",
        "Ouaninou",
        "Sakassou",
        "Sikensi",
        "Sinématiali",
        "Téhini",
        "Tiébissou",
        "Touba",
        "Toulepleu",
        "Vavoua",
        "Zouan-Hounien",
        "Zoukougbeu",
        "Zuénoula",
        "Adiaké",
        "Bangolo",
        "Buyo",
        "Dabakala",
        "Facobly",
        "Gbéléban",
        "Gbon",
        "Kaniasso",
        "Koro",
        "Kouibly",
        "Madinani",
        "Nassian",
        "Ouellé",
        "Prikro",
        "Samatiguila",
        "Sandégué",
        "Tabou",
        "Taabo",
        "Taï",
        "Tioroniaradougou",
        "Transua",
        "Yakassé-Attobrou"
    )

    private data class CityEntry(
        val canonical: String,
        val normalized: String,
        val normalizedTokens: List<String>
    )

    private val catalogEntries: List<CityEntry> = rawCities
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { normalizeForSearch(it) }
        .map { canonical ->
            val normalized = normalizeForSearch(canonical)
            CityEntry(
                canonical = canonical,
                normalized = normalized,
                normalizedTokens = normalized.split(' ').filter { it.isNotEmpty() }
            )
        }

    /** Canonical, deduplicated list of all Côte d'Ivoire cities in the catalog. */
    val allCities: List<String> = catalogEntries.map { it.canonical }

    /**
     * Normalizes a city string for accent-insensitive, punctuation-tolerant comparison.
     */
    fun normalizeForSearch(input: String): String {
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        val withoutMarks = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                when (ch) {
                    '-', '\'', '’', '_', ',', '.' -> withoutMarks.append(' ')
                    else -> withoutMarks.append(ch.lowercaseChar())
                }
            }
        }
        return withoutMarks.toString()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Returns deduplicated matching Côte d'Ivoire cities as soon as [query] contains
     * 1 or more non-blank characters. If the user's text already matches the exact canonical
     * spelling of the only match, returns empty unless there are additional completions.
     */
    fun suggestCities(query: String, maxResults: Int = 8): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val normQuery = normalizeForSearch(trimmed)
        if (normQuery.isEmpty()) return emptyList()
        val compactQuery = normQuery.replace(" ", "")

        val prefixMatches = mutableListOf<String>()
        val tokenPrefixMatches = mutableListOf<String>()
        val substringMatches = mutableListOf<String>()

        for (entry in catalogEntries) {
            if (entry.canonical == trimmed) {
                // Exact canonical spelling already entered: still allow other completions if prefix of another city,
                // e.g. "Abidjan" has no extra prefix matches so dropdown closes cleanly.
                continue
            }
            val compactEntry = entry.normalized.replace(" ", "")
            when {
                entry.normalized.startsWith(normQuery) || compactEntry.startsWith(compactQuery) -> {
                    prefixMatches.add(entry.canonical)
                }
                entry.normalizedTokens.any { it.startsWith(normQuery) } -> {
                    tokenPrefixMatches.add(entry.canonical)
                }
                entry.normalized.contains(normQuery) || compactEntry.contains(compactQuery) -> {
                    substringMatches.add(entry.canonical)
                }
            }
        }

        return (prefixMatches + tokenPrefixMatches + substringMatches)
            .distinct()
            .take(maxResults)
    }

    /**
     * Normalizes a typed city if it matches a known Côte d'Ivoire city ignoring case/accents,
     * or trims manual input otherwise.
     */
    fun canonicalOrManual(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val norm = normalizeForSearch(trimmed)
        return catalogEntries.firstOrNull {
            it.normalized == norm || it.normalized.replace(" ", "") == norm.replace(" ", "")
        }?.canonical ?: trimmed
    }

    /**
     * Heuristic to identify whether a dynamic field represents a city input.
     */
    fun isCityFieldSpec(id: String, systemKey: String, label: String): Boolean {
        val idLower = id.lowercase(Locale.ROOT)
        val sysLower = systemKey.lowercase(Locale.ROOT)
        val labelLower = normalizeForSearch(label)
        return sysLower == DefaultPartnershipFormSchemas.KEY_CITY.lowercase(Locale.ROOT) ||
            idLower == "city" ||
            idLower == "ville" ||
            idLower.contains("city") ||
            idLower.contains("ville") ||
            labelLower.startsWith("ville") ||
            labelLower.contains("ville / zone") ||
            labelLower.contains("ville principale")
    }
}
