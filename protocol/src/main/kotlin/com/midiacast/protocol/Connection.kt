package com.midiacast.protocol

import java.io.BufferedInputStream
import java.io.Closeable
import java.io.IOException
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

internal class Connection(private val socket: Socket) : Closeable {
    private val input = BufferedInputStream(socket.getInputStream())
    private val output = socket.getOutputStream()
    private val writer = Executors.newSingleThreadExecutor()

    val remoteHost: String get() = socket.inetAddress.hostAddress.orEmpty()

    fun timeout(millis: Int) {
        socket.soTimeout = millis
    }

    fun receive(): Message? = try {
        MessageCodec.read(input)
    } catch (e: IOException) {
        null
    }

    fun send(message: Message) {
        try {
            writer.execute { write(message) }
        } catch (e: RejectedExecutionException) {
            return
        }
    }

    fun write(message: Message) {
        try {
            synchronized(output) {
                output.write(MessageCodec.encode(message))
                output.flush()
            }
        } catch (e: IOException) {
            close()
        }
    }

    override fun close() {
        writer.shutdown()
        runCatching { socket.close() }
    }
}
