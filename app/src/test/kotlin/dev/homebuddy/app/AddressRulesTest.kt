package dev.homebuddy.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressRulesTest {
    private val rules = AddressRules("homebuddy.home.arpa")

    private fun expect(target: Target, vararg urls: String) =
        urls.forEach { assertEquals(it, target, rules.decide(it)) }

    @Test
    fun `starts at the calendar`() = assertEquals("https://calendar.homebuddy.home.arpa/", rules.start)

    @Test
    fun `calendar, sign-in, and voice settings open in the app`() = expect(
        Target.APP,
        "https://calendar.homebuddy.home.arpa/",
        "https://calendar.homebuddy.home.arpa/calendar?view=week&date=2026-12-31",
        "https://auth.homebuddy.home.arpa/authorize?state=a|b",
        "https://voice.homebuddy.home.arpa/#/",
        "HTTPS://Calendar.HomeBuddy.Home.Arpa:443/settings",
    )

    @Test
    fun `other https addresses go to the browser`() = expect(
        Target.BROWSER,
        "https://open-meteo.com/",
        "https://finanz.homebuddy.home.arpa/",
        "https://monitoring.homebuddy.home.arpa/",
        "https://homebuddy.home.arpa/",
    )

    @Test
    fun `names that only look similar are not homeBuddy`() = expect(
        Target.BROWSER,
        "https://calendar.homebuddy.home.arpa.example.com/",
        "https://evil-calendar.homebuddy.home.arpa/",
        "https://calendar.homebuddy.home.arpa@example.com/",
        "https://example.com/https://calendar.homebuddy.home.arpa/",
        "https://example.com\\@calendar.homebuddy.home.arpa/",
        "https://example.com?@calendar.homebuddy.home.arpa",
        "https://calendar.homebuddy.home.arpa:8443/",
    )

    @Test
    fun `everything that is not https is ignored`() = expect(
        Target.IGNORE,
        "http://calendar.homebuddy.home.arpa/",
        "file:///sdcard/notes.txt",
        "intent://scan/#Intent;scheme=zxing;end",
        "content://media/external",
        "javascript:alert(1)",
        "about:blank",
        "",
    )

    @Test
    fun `only the calendar may hear`() {
        assertTrue(rules.mayUseMicrophone("https://calendar.homebuddy.home.arpa/"))
        listOf("auth", "voice", "finanz", "evil-calendar").forEach {
            assertFalse(it, rules.mayUseMicrophone("https://$it.homebuddy.home.arpa/"))
        }
        assertFalse(rules.mayUseMicrophone("http://calendar.homebuddy.home.arpa/"))
        assertFalse(rules.mayUseMicrophone("https://example.com/"))
    }
}
