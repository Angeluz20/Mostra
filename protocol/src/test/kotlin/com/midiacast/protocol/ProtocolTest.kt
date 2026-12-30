package com.midiacast.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProtocolTest {
    @Test
    fun `messages survive a round trip`() {
        val messages = listOf(
            Message.Hello(PROTOCOL_VERSION, "123456", 5000, "abc"),
            Message.Load("1", MediaKind.VIDEO),
            Message.Play,
            Message.Rejected(RejectReason.LOCKED),
        )
        val stream = messages.flatMap { MessageCodec.encode(it).toList() }.toByteArray().inputStream()

        messages.forEach { assertEquals(it, MessageCodec.read(stream)) }
        assertNull(MessageCodec.read(stream))
    }

    @Test
    fun `oversized or malformed lines are refused`() {
        assertNull(MessageCodec.read(ByteArray(20_000) { 'a'.code.toByte() }.inputStream()))
        assertNull(MessageCodec.read("not json\n".byteInputStream()))
    }

    @Test
    fun `ranges are parsed and clamped`() {
        assertEquals(ByteRange(0, 9), ByteRange.parse("bytes=0-", 10))
        assertEquals(ByteRange(2, 4), ByteRange.parse("bytes=2-4", 10))
        assertEquals(ByteRange(7, 9), ByteRange.parse("bytes=-3", 10))
        assertEquals(ByteRange(5, 9), ByteRange.parse("bytes=5-999", 10))
        assertNull(ByteRange.parse("bytes=10-", 10))
        assertNull(ByteRange.parse("bytes=4-2", 10))
        assertNull(ByteRange.parse("items=0-1", 10))
    }

    @Test
    fun `pin locks and rotates after repeated failures`() {
        var now = 0L
        val pins = mutableListOf("111111", "222222")
        val guard = PinGuard(clock = { now }, generate = { pins.removeAt(0) }, maxAttempts = 3)

        repeat(3) { assertEquals(RejectReason.WRONG_PIN, guard.check("000000")) }

        assertNotEquals("111111", guard.pin)
        assertEquals(RejectReason.LOCKED, guard.check(guard.pin))
        now = 30_000
        assertNull(guard.check("222222"))
    }
}
