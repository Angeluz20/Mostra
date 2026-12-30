package com.midiacast.mobile.data

import com.midiacast.protocol.MediaKind
import com.midiacast.protocol.Message

data class CastItem(
    val id: String,
    val uri: String,
    val kind: MediaKind,
    val mimeType: String,
    val size: Long,
)

data class Tv(val name: String)

data class TvEndpoint(val host: String, val port: Int)

enum class CastError { WRONG_PIN, LOCKED, INCOMPATIBLE, UNREACHABLE, LOST, PLAYBACK }

sealed interface Link {
    data object Disconnected : Link
    data object Connecting : Link
    data class Connected(val tvName: String) : Link
}

data class CastState(
    val link: Link = Link.Disconnected,
    val items: List<CastItem> = emptyList(),
    val currentId: String? = null,
    val status: Message.Status? = null,
    val error: CastError? = null,
)

fun List<CastItem>.neighbor(currentId: String?, step: Int): CastItem? {
    if (isEmpty()) return null
    val index = indexOfFirst { it.id == currentId }
    if (index == -1) return first()
    return this[(index + step).mod(size)]
}

fun parseEndpoint(text: String, defaultPort: Int): TvEndpoint? {
    val parts = text.trim().split(':')
    val host = parts[0]
    if (parts.size > 2 || host.isEmpty() || host.any { it.isWhitespace() || it == '/' }) return null
    val port = if (parts.size == 2) parts[1].toIntOrNull() ?: return null else defaultPort
    return if (port in 1..65535) TvEndpoint(host, port) else null
}
