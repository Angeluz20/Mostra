package com.midiacast.protocol

import java.io.Closeable
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore

class ControlServer(
    private val guard: PinGuard,
    private val tvName: String,
    private val listener: Listener,
    preferredPort: Int = CONTROL_PORT,
) : Closeable {
    interface Listener {
        fun onPaired(host: String, mediaPort: Int, token: String)
        fun onMessage(message: Message)
        fun onDisconnected()
        fun onPinChanged(pin: String)
    }

    private val server = bind(preferredPort)
    private val pool = Executors.newCachedThreadPool()
    private val slots = Semaphore(MAX_CONNECTIONS)
    private val connections = ConcurrentHashMap.newKeySet<Connection>()
    private val lock = Any()
    private var active: Connection? = null

    val port: Int get() = server.localPort

    fun start() {
        pool.execute {
            while (!server.isClosed) {
                val socket = try {
                    server.accept()
                } catch (e: IOException) {
                    break
                }
                accept(socket)
            }
        }
    }

    fun send(message: Message) {
        synchronized(lock) { active }?.send(message)
    }

    private fun accept(socket: Socket) {
        if (!slots.tryAcquire()) {
            runCatching { socket.close() }
            return
        }
        pool.execute {
            try {
                Connection(socket).use { serve(it) }
            } catch (e: IOException) {
                runCatching { socket.close() }
            } finally {
                slots.release()
            }
        }
    }

    private fun serve(connection: Connection) {
        connections += connection
        try {
            connection.timeout(HELLO_TIMEOUT_MS)
            val hello = connection.receive() as? Message.Hello ?: return
            if (!pair(connection, hello)) return
            connection.timeout(IDLE_TIMEOUT_MS)
            while (true) {
                val message = connection.receive() ?: break
                synchronized(lock) { dispatch(connection, message) }
            }
        } finally {
            connections -= connection
            synchronized(lock) { leave(connection) }
        }
    }

    private fun dispatch(connection: Connection, message: Message) {
        when {
            connection !== active -> return
            message is Message.Ping -> connection.send(message)
            else -> listener.onMessage(message)
        }
    }

    private fun leave(connection: Connection) {
        if (active === connection) {
            active = null
            listener.onDisconnected()
        }
    }

    private fun pair(connection: Connection, hello: Message.Hello): Boolean {
        val rejection = if (hello.version != PROTOCOL_VERSION) {
            RejectReason.INCOMPATIBLE
        } else {
            val before = guard.pin
            guard.check(hello.pin).also { if (guard.pin != before) listener.onPinChanged(guard.pin) }
        }
        if (rejection != null) {
            connection.write(Message.Rejected(rejection))
            return false
        }
        synchronized(lock) {
            active?.close()
            active = connection
            listener.onPaired(connection.remoteHost, hello.mediaPort, hello.token)
            connection.send(Message.Accepted(tvName))
        }
        return true
    }

    override fun close() {
        runCatching { server.close() }
        connections.forEach { it.close() }
        pool.shutdown()
    }

    private companion object {
        const val MAX_CONNECTIONS = 10
        const val HELLO_TIMEOUT_MS = 10_000
        const val IDLE_TIMEOUT_MS = 20_000

        fun bind(preferred: Int): ServerSocket = try {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(preferred))
            }
        } catch (e: IOException) {
            ServerSocket(0)
        }
    }
}
