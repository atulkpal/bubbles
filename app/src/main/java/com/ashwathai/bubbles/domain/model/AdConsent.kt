package com.ashwathai.bubbles.domain.model

/** The player's answer to "can ads be personalised?" (V1.4_SPEC §1). */
enum class AdConsent { UNKNOWN, GRANTED, DENIED }

/** Pure consent rules, kept apart from Android so they can be unit tested. */
object AdConsentRules {

    /** EEA (EU + Iceland, Liechtenstein, Norway), the UK and Switzerland: personalised ads need a yes first. */
    val REGULATED_COUNTRIES: Set<String> = setOf(
        "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT",
        "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE",
        "IS", "LI", "NO",
        "GB", "UK", "CH"
    )

    fun isRegulated(country: String?): Boolean =
        country != null && country.trim().uppercase() in REGULATED_COUNTRIES

    /** First non-blank of SIM, network and locale country. */
    fun pickCountry(sim: String?, network: String?, locale: String?): String? =
        listOf(sim, network, locale).firstOrNull { !it.isNullOrBlank() }?.trim()?.uppercase()

    /** Show the one-time choice card? Only to regulated players who have not answered. */
    fun shouldAsk(consent: AdConsent, country: String?): Boolean =
        consent == AdConsent.UNKNOWN && isRegulated(country)

    /**
     * What to pass to `LevelPlay.setConsent`: null means "don't call it" (no answer and not in a
     * regulated country: GDPR doesn't apply). A regulated player with no answer gets false.
     */
    fun sdkConsent(consent: AdConsent, country: String?): Boolean? = when (consent) {
        AdConsent.GRANTED -> true
        AdConsent.DENIED -> false
        AdConsent.UNKNOWN -> if (isRegulated(country)) false else null
    }

    /** US state-privacy "do not sell" flag: on when the player said no. */
    fun doNotSell(consent: AdConsent): Boolean = consent == AdConsent.DENIED

    /** The Settings toggle position: on only when personalised ads are actually allowed. */
    fun toggleOn(consent: AdConsent, country: String?): Boolean = sdkConsent(consent, country) != false
}
