package com.midiacast.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PairingLinkTest {
    @Test
    fun `a link survives encoding`() {
        val link = PairingLink("192.168.0.101", 47800, "012345")

        assertEquals(link, PairingLink.parse(link.encode()))
    }

    @Test
    fun `foreign codes and public addresses are refused`() {
        listOf(
            "https://example.com",
            "mostra://8.8.8.8:47800/123456",
            "mostra://172.32.0.1:47800/123456",
            "mostra://192.168.0.999:47800/123456",
            "mostra://192.168.0.2:70000/123456",
            "mostra://192.168.0.2:47800/12345",
            "mostra://tv.local:47800/123456",
        ).forEach { assertNull(it, PairingLink.parse(it)) }
    }
}
