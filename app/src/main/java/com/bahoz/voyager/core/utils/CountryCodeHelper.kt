package com.bahoz.voyager.core.utils

import java.util.Locale

/**
 * Normalizes country codes to standard 2-letter ISO (alpha-2)
 * and strictly filters locations to European Interrail / DiscoverEU participating countries.
 */
object CountryCodeHelper {

    /**
     * Complete list of all 33 Interrail / DiscoverEU participating countries in Europe
     * plus closely associated European microstates enclosed by or bordering them.
     */
    val INTERRAIL_COUNTRIES: Set<String> = setOf(
        "AT", // Austria
        "BE", // Belgium
        "BA", // Bosnia and Herzegovina
        "BG", // Bulgaria
        "HR", // Croatia
        "CZ", // Czech Republic
        "DK", // Denmark
        "EE", // Estonia
        "FI", // Finland
        "FR", // France
        "DE", // Germany
        "GB", // Great Britain / UK
        "GR", // Greece
        "HU", // Hungary
        "IE", // Ireland
        "IT", // Italy
        "LV", // Latvia
        "LT", // Lithuania
        "LU", // Luxembourg
        "ME", // Montenegro
        "NL", // Netherlands
        "MK", // North Macedonia
        "NO", // Norway
        "PL", // Poland
        "PT", // Portugal
        "RO", // Romania
        "RS", // Serbia
        "SK", // Slovakia
        "SI", // Slovenia
        "ES", // Spain
        "SE", // Sweden
        "CH", // Switzerland
        "TR", // Turkey
        // Associated European microstates
        "MC", // Monaco
        "LI", // Liechtenstein
        "SM", // San Marino
        "AD", // Andorra
        "VA"  // Vatican City
    )

    /**
     * Maps 3-letter ISO (alpha-3) codes and full country names to standard 2-letter ISO (alpha-2).
     */
    private val ISO3_TO_ISO2: Map<String, String> = mapOf(
        "AUT" to "AT", "AUSTRIA" to "AT",
        "BEL" to "BE", "BELGIUM" to "BE",
        "BIH" to "BA", "BOSNIA" to "BA", "BOSNIA AND HERZEGOVINA" to "BA",
        "BGR" to "BG", "BULGARIA" to "BG",
        "HRV" to "HR", "CROATIA" to "HR",
        "CZE" to "CZ", "CZECH" to "CZ", "CZECHIA" to "CZ", "CZECH REPUBLIC" to "CZ",
        "DNK" to "DK", "DENMARK" to "DK",
        "EST" to "EE", "ESTONIA" to "EE",
        "FIN" to "FI", "FINLAND" to "FI",
        "FRA" to "FR", "FRANCE" to "FR",
        "DEU" to "DE", "GERMANY" to "DE", "DEUTSCHLAND" to "DE",
        "GBR" to "GB", "UNITED KINGDOM" to "GB", "UK" to "GB",
        "GRC" to "GR", "GREECE" to "GR",
        "HUN" to "HU", "HUNGARY" to "HU",
        "IRL" to "IE", "IRELAND" to "IE",
        "ITA" to "IT", "ITALY" to "IT", "ITALIA" to "IT",
        "LVA" to "LV", "LATVIA" to "LV",
        "LTU" to "LT", "LITHUANIA" to "LT",
        "LUX" to "LU", "LUXEMBOURG" to "LU",
        "MNE" to "ME", "MONTENEGRO" to "ME",
        "NLD" to "NL", "NETHERLANDS" to "NL", "HOLLAND" to "NL",
        "MKD" to "MK", "NORTH MACEDONIA" to "MK", "MACEDONIA" to "MK",
        "NOR" to "NO", "NORWAY" to "NO",
        "POL" to "PL", "POLAND" to "PL", "POLSKA" to "PL",
        "PRT" to "PT", "PORTUGAL" to "PT",
        "ROU" to "RO", "ROMANIA" to "RO",
        "SRB" to "RS", "SERBIA" to "RS",
        "SVK" to "SK", "SLOVAKIA" to "SK",
        "SVN" to "SI", "SLOVENIA" to "SI",
        "ESP" to "ES", "SPAIN" to "ES", "ESPANA" to "ES",
        "SWE" to "SE", "SWEDEN" to "SE",
        "CHE" to "CH", "SWITZERLAND" to "CH", "SUISSE" to "CH", "SCHWEIZ" to "CH",
        "TUR" to "TR", "TURKEY" to "TR", "TURKIYE" to "TR",
        "MCO" to "MC", "MONACO" to "MC",
        "LIE" to "LI", "LIECHTENSTEIN" to "LI",
        "SMR" to "SM", "SAN MARINO" to "SM",
        "AND" to "AD", "ANDORRA" to "AD",
        "VAT" to "VA", "VATICAN" to "VA"
    )

    /**
     * Normalizes a country string (e.g. "FRA", "fra", "France", "fr") to standard 2-letter uppercase ISO ("FR").
     */
    fun normalize(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val upper = raw.trim().uppercase(Locale.ROOT)
        if (upper.length == 2) {
            return upper
        }
        return ISO3_TO_ISO2[upper] ?: upper.take(2)
    }

    /**
     * Returns true if the given country code or name belongs to an Interrail European country.
     * Rejects countries like USA (US), Canada (CA), etc.
     */
    fun isInterrailCountry(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val normalized = normalize(raw) ?: return false
        return normalized in INTERRAIL_COUNTRIES
    }
}
