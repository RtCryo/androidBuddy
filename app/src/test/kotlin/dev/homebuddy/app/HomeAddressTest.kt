package dev.homebuddy.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeAddressTest {
    @Test
    fun `accepts private addresses`() {
        listOf("192.168.1.20", "10.0.0.1", "172.16.0.1", "172.31.255.254").forEach { assertEquals(it, HomeAddress.parse(it)) }
        assertEquals("192.168.1.2", HomeAddress.parse(" 192.168.1.2 "))
    }

    @Test
    fun `refuses incomplete, public, and malformed addresses`() {
        listOf(
            "", "192.168.1", "192.168.1.300", "8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.1.1", "127.0.0.1",
            "192.168.1.01", "192.168.1.1.1", "192.168.1.-1", "homebuddy.local", "fe80::1",
        ).forEach { assertNull(it, HomeAddress.parse(it)) }
    }
}
