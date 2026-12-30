package com.midiacast.tv

import androidx.lifecycle.ViewModel
import com.midiacast.tv.data.TvReceiver

class TvViewModel(private val receiver: TvReceiver) : ViewModel() {
    val state = receiver.state
    val commands = receiver.commands

    fun start() = receiver.start()

    fun stop() = receiver.stop()

    fun dismissMedia() = receiver.dismissMedia()

    fun reportStatus(id: String, positionMs: Long, durationMs: Long, playing: Boolean) =
        receiver.reportStatus(id, positionMs, durationMs, playing)

    fun reportFailure(id: String) = receiver.reportFailure(id)

    override fun onCleared() = receiver.stop()
}
