package com.bahoz.voyager.core.utils

import java.util.Locale

object RailwayNameFormatter {

    private val lowercaseParticles = setOf(
        "de", "du", "des", "la", "le", "les", "sur", "sous", "en", "aux",
        "am", "an", "der", "die", "das", "ob", "i", "del", "della",
        "und", "et", "bei", "di", "d'", "l'"
    )

    private val uppercasePreserve = setOf(
        "TGV", "TER", "ICE", "IC", "EC", "AVE", "SBB", "CFF", "FFS",
        "SNCF", "CDG", "ZOB", "RER", "HB", "ÖBB", "DB", "FS", "PKP",
        "RENFE", "CFL", "NS", "S", "U", "TLG", "ALVIA", "AVLO", "OUIGO", "CP"
    )

    private val aliasMap = mapOf(
        "Paris Nord" to "Paris Gare du Nord",
        "Paris Est" to "Paris Gare de l'Est",
        "Paris Lyon" to "Paris Gare de Lyon",
        "Paris Montparnasse" to "Paris Gare Montparnasse",
        "London St Pancras" to "London St Pancras International",
        "Berlin Hauptbahnhof" to "Berlin Hbf",
        "Berlin Hbf" to "Berlin Hbf",
        "München Hauptbahnhof" to "München Hbf",
        "München Hbf" to "München Hbf",
        "Frankfurt Main Hbf" to "Frankfurt (Main) Hbf",
        "Frankfurt(Main)Hbf" to "Frankfurt (Main) Hbf",
        "Frankfurt Hauptbahnhof" to "Frankfurt (Main) Hbf",
        "Hamburg Hauptbahnhof" to "Hamburg Hbf",
        "Köln Hauptbahnhof" to "Köln Hbf",
        "Wien Hauptbahnhof" to "Wien Hbf",
        "Wien Hbf" to "Wien Hbf",
        "Amsterdam Centraal" to "Amsterdam Centraal",
        "Amsterdam Centraal Station" to "Amsterdam Centraal",
        "Milano Centrale" to "Milano Centrale",
        "Roma Termini" to "Roma Termini",
        "Praha Hlavni Nadrazi" to "Praha hl.n.",
        "Praha hl. n." to "Praha hl.n.",
        "Praha hl.n." to "Praha hl.n."
    )

    private val normalizedAliasMap = aliasMap.entries.associate { (k, v) ->
        normalizeKey(k) to v
    }

    private fun normalizeKey(s: String): String {
        return s.replace(Regex("[^a-zA-Z0-9]"), "").lowercase(Locale.ROOT)
    }

    /**
     * Converts GTFS names to clean Title Case across spaces, hyphens (-), and slashes (/),
     * preserving European lowercase particles in the middle of a name, preserving railway
     * acronyms in UPPERCASE, and standardizing European hub names.
     */
    fun format(rawName: String?): String {
        if (rawName.isNullOrBlank()) return ""
        var formatted = rawName.trim()

        // 0. Strip redundant foreign station prefixes/suffixes
        formatted = formatted.replace(
            Regex("^(Estaci[óo]n\\s+de\\s+(tren|ferrocarril|autobuses|autobús|autobus)|Train\\s+Station|Railway\\s+Station)\\s+", RegexOption.IGNORE_CASE),
            ""
        ).trim()
        formatted = formatted.replace(
            Regex("\\s+(Train\\s+Station|Railway\\s+Station)$", RegexOption.IGNORE_CASE),
            ""
        ).trim()

        // 0b. Replace full "Hauptbahnhof" with standard "Hbf"
        formatted = formatted.replace(Regex("\\bHauptbahnhof\\b", RegexOption.IGNORE_CASE), "Hbf").trim()

        // 0c. Normalize Czech "hl. n." spacing to "hl.n."
        formatted = formatted.replace(Regex("\\bhl\\.\\s*n\\.\\b", RegexOption.IGNORE_CASE), "hl.n.").trim()

        // 1. Remove trailing GTFS artifact noise like ", -", ",-", trailing commas, hyphens, colons
        formatted = formatted.replace(Regex("[,\\-–—:;\\s]+$"), "").trim()
        formatted = formatted.replace(Regex("^[,\\-–—:;\\s]+"), "").trim()
        formatted = formatted.replace(", -", "").replace(",-", "")

        // 2. Normalize raw numeric codes in brackets (like "(8000001)" or "(DE)")
        formatted = formatted.replace(Regex("\\(\\s*\\d+\\s*\\)"), "").trim()

        // 3. Check alias match
        val directMatch = normalizedAliasMap[normalizeKey(formatted)]
        if (directMatch != null) {
            return directMatch
        }

        // 4. Ensure space around brackets for readable word splitting
        formatted = formatted.replace("(", " (").replace(")", ") ")
        formatted = formatted.replace(Regex("\\s+"), " ").trim()

        // 4b. Handle French elisions with apostrophes: l', d'
        formatted = formatted.replace(Regex("\\b([ldLD])['’]([\\p{L}]+)")) { match ->
            val particle = match.groupValues[1].lowercase(Locale.ROOT)
            val rest = match.groupValues[2]
            val restFormatted = if (rest.all { it.isUpperCase() || !it.isLetter() }) {
                rest.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
            } else {
                rest.replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
            "$particle'$restFormatted"
        }

        // 5. Title Case across spaces, hyphens (-), and slashes (/)
        val wordPattern = Regex("[\\p{L}\\p{N}’'\\.]+")
        var wordIndex = 0

        val transformed = wordPattern.replace(formatted) { matchResult ->
            val word = matchResult.value
            val isFirstWord = (wordIndex == 0)
            wordIndex++

            val upper = word.uppercase(Locale.ROOT)
            val lower = word.lowercase(Locale.ROOT)

            when {
                lower in setOf("hl.n.", "hl.n") -> "hl.n."
                upper in uppercasePreserve -> {
                    if (upper == "HBF") "Hbf" else upper
                }
                !isFirstWord && lower in lowercaseParticles -> {
                    lower
                }
                word.all { it.isUpperCase() || !it.isLetter() } && word.any { it.isLetter() } -> {
                    // ALL CAPS word -> Title Case
                    word.lowercase(Locale.ROOT).replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
                    }
                }
                word.all { it.isLowerCase() || !it.isLetter() } && word.any { it.isLetter() } -> {
                    // all lowercase word -> Title Case (unless it's a particle handled above)
                    word.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
                    }
                }
                else -> {
                    // Mixed case (e.g. McDonald, Alacant, l'Est)
                    if (isFirstWord && word.isNotEmpty() && word[0].isLowerCase()) {
                        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                    } else {
                        word
                    }
                }
            }
        }

        return normalizedAliasMap[normalizeKey(transformed)] ?: transformed
    }
}
