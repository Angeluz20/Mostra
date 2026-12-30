package com.midiacast.mobile.data

import com.midiacast.protocol.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CastModelsTest {
    private val items = listOf("a", "b", "c").map { CastItem(it, it, MediaKind.PHOTO, "image/jpeg", 1) }

    @Test
    fun `next and previous wrap around`() {
        assertEquals("a", items.neighbor("c", 1)?.id)
        assertEquals("c", items.neighbor("a", -1)?.id)
        assertEquals("a", items.neighbor(null, 1)?.id)
        assertNull(emptyList<CastItem>().neighbor("a", 1))
    }

    @Test
    fun `manual address accepts an optional port`() {
        assertEquals(TvEndpoint("192.168.0.10", 47800), parseEndpoint(" 192.168.0.10 ", 47800))
        assertEquals(TvEndpoint("192.168.0.10", 9000), parseEndpoint("192.168.0.10:9000", 47800))
        assertNull(parseEndpoint("192.168.0.10:abc", 47800))
        assertNull(parseEndpoint("http://tv", 47800))
        assertNull(parseEndpoint("", 47800))
    }
}
