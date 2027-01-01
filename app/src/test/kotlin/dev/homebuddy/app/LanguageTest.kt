package dev.homebuddy.app

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageTest {
    @Test
    fun takesGermanAndEnglishAndNothingElse() {
        assertEquals("de", Language.of("de"))
        assertEquals("en", Language.of("en"))
        for (other in listOf(null, "", "fr", "DE", "de-AT")) assertEquals("en", Language.of(other))
    }

    @Test
    fun hearsOnlyTheCalendar() {
        assertEquals("https://calendar.home.test", AddressRules("home.test").languageOrigin)
    }
}
