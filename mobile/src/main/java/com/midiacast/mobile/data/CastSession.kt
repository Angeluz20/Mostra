package com.midiacast.mobile.data

import com.midiacast.protocol.Message
import kotlinx.coroutines.flow.StateFlow

interface CastSession {
    val state: StateFlow<CastState>
    fun connect(endpoint: TvEndpoint, pin: String)
    fun disconnect()
    fun report(error: CastError)
    fun addMedia(uris: List<String>)
    fun show(item: CastItem)
    fun send(command: Message)
    fun stopMedia()
    fun stepVolume(direction: Int)
    fun setVolume(percent: Int)
    fun toggleMute()
}
