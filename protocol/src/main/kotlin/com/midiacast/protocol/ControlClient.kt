package com.midiacast.protocol

import java.io.Closeable
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ControlClient private constructor(
    private val connection: Connection,
    val tvName: String,
) : Closeable {
    private val scheduler = Executors.newSingleThreadScheduledExecutor()
    @Volatile
    private var closed = false

    val tvHost: String get() = connection.remoteHost

    fun listen(onMessage: (Message) -> Unit, onLost: () -> Unit) {
        connection.timeout(IDLE_TIMEOUT_MS)
        scheduler.scheduleWithFixedDelay(
            { connection.send(Message.Ping) },
            PING_SECONDS,
            PING_SECONDS,
            TimeUnit.SECONDS,
        )
        Thread {
            while (true) {
                val message = connection.receive() ?: break
                if (message !is Message.Ping) onMessage(message)
            }
            if (!closed) {
                close()
                onLost()
            }
        }.apply { isDaemon = true }.start()
    }

    fun send(message: Message) = connection.send(message)

    override fun close() {
        closed = true
        scheduler.shutdownNow()
        connection.close()
    }

    sealed interface Result {
        data class Connected(val client: ControlClient) : Result
        data class Refused(val reason: RejectReason) : Result
        data object Unreachable : Result
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 5_000
        private const val IDLE_TIMEOUT_MS = 20_000
        private const val PING_SECONDS = 5L

        fun connect(host: String, port: Int, pin: String, mediaPort: Int, token: String): Result {
            val socket = Socket()
            return try {
                socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                val connection = Connection(socket)
                connection.timeout(CONNECT_TIMEOUT_MS)
                connection.write(Message.Hello(PROTOCOL_VERSION, pin, mediaPort, token))
                when (val reply = connection.receive()) {
                    is Message.Accepted -> Result.Connected(ControlClient(connection, reply.tvName))
                    is Message.Rejected -> Result.Refused(reply.reason).also { connection.close() }
                    else -> Result.Unreachable.also { connection.close() }
                }
            } catch (e: IOException) {
                runCatching { socket.close() }
                Result.Unreachable
            } catch (e: IllegalArgumentException) {
                runCatching { socket.close() }
                Result.Unreachable
            }
        }
    }
}
