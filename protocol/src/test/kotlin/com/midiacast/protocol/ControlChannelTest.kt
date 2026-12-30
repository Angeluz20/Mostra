package com.midiacast.protocol

import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlChannelTest {
    private val events = LinkedBlockingQueue<String>()
    private val server = ControlServer(
        guard = PinGuard(generate = { "123456" }),
        tvName = "Sala",
        listener = object : ControlServer.Listener {
            override fun onPaired(host: String, mediaPort: Int, token: String) {
                events += "paired $mediaPort $token"
            }

            override fun onMessage(message: Message) {
                events += message.toString()
            }

            override fun onDisconnected() {
                events += "disconnected"
            }

            override fun onPinChanged(pin: String) = Unit
        },
        preferredPort = 0,
    ).apply { start() }

    @After
    fun tearDown() = server.close()

    private fun next() = events.poll(5, TimeUnit.SECONDS)

    private fun connect(pin: String) = ControlClient.connect("127.0.0.1", server.port, pin, 4000, "tok")

    @Test
    fun `wrong pin is refused and nothing is paired`() {
        assertEquals(ControlClient.Result.Refused(RejectReason.WRONG_PIN), connect("000000"))
        assertTrue(events.isEmpty())
    }

    @Test
    fun `commands and status flow in both directions`() {
        val client = (connect("123456") as ControlClient.Result.Connected).client
        val received = LinkedBlockingQueue<Message>()
        client.listen(onMessage = { received += it }, onLost = {})

        assertEquals("Sala", client.tvName)
        assertEquals("paired 4000 tok", next())
        client.send(Message.Load("1", MediaKind.PHOTO))
        assertEquals("Load(id=1, kind=PHOTO)", next())
        server.send(Message.Status("1", 5, 10, true))
        assertEquals(Message.Status("1", 5, 10, true), received.poll(5, TimeUnit.SECONDS))
        client.close()
        assertEquals("disconnected", next())
    }

    @Test
    fun `a newly paired phone replaces the previous one`() {
        val first = (connect("123456") as ControlClient.Result.Connected).client
        val lost = LinkedBlockingQueue<Boolean>()
        first.listen(onMessage = {}, onLost = { lost += true })

        val second = (connect("123456") as ControlClient.Result.Connected).client

        assertEquals(true, lost.poll(5, TimeUnit.SECONDS))
        second.close()
    }
}
