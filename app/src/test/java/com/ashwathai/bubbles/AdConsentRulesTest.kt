package com.ashwathai.bubbles

import com.ashwathai.bubbles.domain.model.AdConsent
import com.ashwathai.bubbles.domain.model.AdConsentRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** V1.4_SPEC §1: who is asked, and what reaches the ad SDK before and after an answer. */
class AdConsentRulesTest {

    @Test
    fun `EEA, UK and Switzerland are regulated, India and the US are not`() {
        listOf("DE", "fr", "IE", "NO", "IS", "LI", "GB", "CH").forEach { assertTrue(it, AdConsentRules.isRegulated(it)) }
        listOf("IN", "US", "BR", "JP", "", null).forEach { assertFalse("$it", AdConsentRules.isRegulated(it)) }
    }

    @Test
    fun `all 27 EU countries plus Iceland, Liechtenstein, Norway, UK and Switzerland are covered`() {
        val eu = listOf("AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT",
            "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE")
        assertEquals(27, eu.size)
        (eu + listOf("IS", "LI", "NO", "GB", "CH")).forEach { assertTrue(it, AdConsentRules.isRegulated(it)) }
    }

    @Test
    fun `country comes from SIM first, then network, then locale`() {
        assertEquals("DE", AdConsentRules.pickCountry("de", "in", "US"))
        assertEquals("IN", AdConsentRules.pickCountry("", "in", "US"))
        assertEquals("US", AdConsentRules.pickCountry(null, " ", "US"))
        assertNull(AdConsentRules.pickCountry(null, null, ""))
    }

    @Test
    fun `only unanswered regulated players are asked`() {
        assertTrue(AdConsentRules.shouldAsk(AdConsent.UNKNOWN, "FR"))
        assertFalse(AdConsentRules.shouldAsk(AdConsent.GRANTED, "FR"))
        assertFalse(AdConsentRules.shouldAsk(AdConsent.DENIED, "FR"))
        assertFalse(AdConsentRules.shouldAsk(AdConsent.UNKNOWN, "IN"))
    }

    @Test
    fun `no answer in a regulated country means no personalised ads`() {
        assertEquals(false, AdConsentRules.sdkConsent(AdConsent.UNKNOWN, "FR"))
        assertFalse(AdConsentRules.toggleOn(AdConsent.UNKNOWN, "FR"))
    }

    @Test
    fun `no answer outside regulated countries leaves the SDK default`() {
        assertNull(AdConsentRules.sdkConsent(AdConsent.UNKNOWN, "IN"))
        assertTrue(AdConsentRules.toggleOn(AdConsent.UNKNOWN, "IN"))
    }

    @Test
    fun `an answer is passed through everywhere and drives do-not-sell`() {
        for (c in listOf("FR", "IN", null)) {
            assertEquals(true, AdConsentRules.sdkConsent(AdConsent.GRANTED, c))
            assertEquals(false, AdConsentRules.sdkConsent(AdConsent.DENIED, c))
            assertTrue(AdConsentRules.toggleOn(AdConsent.GRANTED, c))
            assertFalse(AdConsentRules.toggleOn(AdConsent.DENIED, c))
        }
        assertTrue(AdConsentRules.doNotSell(AdConsent.DENIED))
        assertFalse(AdConsentRules.doNotSell(AdConsent.GRANTED))
        assertFalse(AdConsentRules.doNotSell(AdConsent.UNKNOWN))
    }
}
