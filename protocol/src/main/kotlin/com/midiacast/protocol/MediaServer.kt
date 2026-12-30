package com.midiacast.protocol

import java.io.BufferedInputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

interface MediaSource {
    val mimeType: String
    val size: Long
    fun open(offset: Long): InputStream
}

class MediaServer(
    private val token: String,
    private val lookup: (String) -> MediaSource?,
    private val allowedHost: () -> String?,
) : Closeable {
    private val server = ServerSocket(0)
    private val clients = ConcurrentHashMap.newKeySet<Socket>()
    private val pool = Executors.newCachedThreadPool()

    val port: Int get() = server.localPort

    fun start() {
        pool.execute {
            while (!server.isClosed) {
                val socket = try {
                    server.accept()
                } catch (e: IOException) {
                    break
                }
                clients += socket
                pool.execute { serve(socket) }
            }
        }
    }

    private fun serve(socket: Socket) {
        try {
            socket.use {
                if (it.inetAddress.hostAddress != allowedHost()) return
                it.soTimeout = REQUEST_TIMEOUT_MS
                respond(BufferedInputStream(it.getInputStream()), it.getOutputStream())
            }
        } catch (e: IOException) {
            return
        } finally {
            clients -= socket
        }
    }

    private fun respond(input: InputStream, output: OutputStream) {
        val request = readLine(input)?.split(' ') ?: return
        var range: String? = null
        var headers = 0
        while (headers++ < MAX_HEADERS) {
            val line = readLine(input) ?: return
            if (line.isEmpty()) break
            if (line.startsWith("Range:", ignoreCase = true)) range = line.substringAfter(':')
        }
        val method = request.getOrNull(0)
        val path = request.getOrNull(1).orEmpty().split('/')
        if (method != "GET" && method != "HEAD") return head(output, "405 Method Not Allowed")
        if (path.size != 3 || path[1] != token) return head(output, "404 Not Found")
        val source = lookup(path[2]) ?: return head(output, "404 Not Found")

        val size = source.size
        val requested = range?.let { ByteRange.parse(it, size) }
        if (range != null && requested == null) {
            return head(output, "416 Range Not Satisfiable", "Content-Range: bytes */$size")
        }
        val slice = requested ?: ByteRange(0, size - 1)
        val extra = buildList {
            add("Content-Type: ${source.mimeType}")
            add("Accept-Ranges: bytes")
            if (requested != null) add("Content-Range: bytes ${slice.start}-${slice.endInclusive}/$size")
        }
        val status = if (requested == null) "200 OK" else "206 Partial Content"
        head(output, status, *extra.toTypedArray(), length = slice.length)
        if (method == "GET") source.open(slice.start).use { copy(it, output, slice.length) }
        output.flush()
    }

    private fun head(output: OutputStream, status: String, vararg headers: String, length: Long = 0) {
        val text = buildString {
            append("HTTP/1.1 $status\r\n")
            headers.forEach { append("$it\r\n") }
            append("Content-Length: $length\r\nConnection: close\r\n\r\n")
        }
        output.write(text.toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    private fun copy(input: InputStream, output: OutputStream, length: Long) {
        val buffer = ByteArray(64 * 1024)
        var remaining = length
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (read == -1) return
            output.write(buffer, 0, read)
            remaining -= read
        }
    }

    override fun close() {
        server.close()
        clients.forEach { runCatching { it.close() } }
        pool.shutdownNow()
    }

    private companion object {
        const val REQUEST_TIMEOUT_MS = 15_000
        const val MAX_HEADERS = 64
    }
}
