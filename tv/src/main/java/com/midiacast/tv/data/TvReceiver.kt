package com.midiacast.tv.data

import com.midiacast.protocol.PairingLink
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

data class RemoteMedia(val id: String, val url: String, val sequence: Int)

data class ReceiverState(
    val name: String,
    val pin: String,
    val host: String? = null,
    val port: Int = 0,
    val connected: Boolean = false,
    val media: RemoteMedia? = null,
) {
    val address: String? get() = host?.let { "$it:$port" }
    val pairingLink: String? get() = host?.let { PairingLink(it, port, pin).encode() }
}

sealed interface PlayerCommand {
    data object Play : PlayerCommand
    data object Pause : PlayerCommand
    data object Toggle : PlayerCommand
    data class SeekTo(val positionMs: Long) : PlayerCommand
    data class SeekBy(val deltaMs: Long) : PlayerCommand
}

interface TvReceiver {
    val state: StateFlow<ReceiverState>
    val commands: SharedFlow<PlayerCommand>
    fun start()
    fun stop()
    fun dismissMedia()
    fun reportStatus(id: String, positionMs: Long, durationMs: Long, playing: Boolean)
    fun reportFailure(id: String)
}
