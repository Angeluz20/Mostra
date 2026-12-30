package com.midiacast.protocol

import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaServerTest {
    private val source = object : MediaSource {
        override val mimeType = "video/mp4"
        override val size = 10L
        override fun open(offset: Long): InputStream =
            "0123456789".substring(offset.toInt()).byteInputStream()
    }
    private var allowed = "127.0.0.1"
    private val server = MediaServer("secret", { if (it == "a") source else null }, { allowed })
        .apply { start() }

    @After
    fun tearDown() = server.close()

    private fun request(path: String, range: String? = null): HttpURLConnection =
        (URL("http://127.0.0.1:${server.port}$path").openConnection() as HttpURLConnection).apply {
            range?.let { setRequestProperty("Range", it) }
        }

    @Test
    fun `serves the whole file`() {
        val connection = request("/secret/a")

        assertEquals(200, connection.responseCode)
        assertEquals("0123456789", connection.inputStream.reader().readText())
    }

    @Test
    fun `serves a range so video can seek`() {
        val connection = request("/secret/a", "bytes=3-5")

        assertEquals(206, connection.responseCode)
        assertEquals("bytes 3-5/10", connection.getHeaderField("Content-Range"))
        assertEquals("345", connection.inputStream.reader().readText())
    }

    @Test
    fun `hides files from a wrong token or unknown id`() {
        assertEquals(404, request("/other/a").responseCode)
        assertEquals(404, request("/secret/b").responseCode)
        assertEquals(416, request("/secret/a", "bytes=50-").responseCode)
    }

    @Test(expected = java.io.IOException::class)
    fun `drops a host that is not the paired tv`() {
        allowed = "10.0.0.9"

        request("/secret/a").responseCode
    }
}
