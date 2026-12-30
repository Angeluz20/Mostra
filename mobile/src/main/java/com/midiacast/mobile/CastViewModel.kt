package com.midiacast.mobile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midiacast.mobile.data.CastError
import com.midiacast.mobile.data.CastItem
import com.midiacast.mobile.data.CastSession
import com.midiacast.mobile.data.Tv
import com.midiacast.mobile.data.TvDiscovery
import com.midiacast.mobile.data.TvEndpoint
import com.midiacast.mobile.data.neighbor
import com.midiacast.mobile.data.parseEndpoint
import com.midiacast.protocol.CONTROL_PORT
import com.midiacast.protocol.Message
import com.midiacast.protocol.PairingLink
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Target {
    data class Discovered(val tv: Tv) : Target
    data class Manual(val address: String) : Target
}

class CastViewModel(
    private val session: CastSession,
    private val discovery: TvDiscovery,
) : ViewModel() {
    val state = session.state
    val tvs = discovery.tvs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun connect(target: Target, pin: String) {
        viewModelScope.launch {
            val endpoint = when (target) {
                is Target.Discovered -> discovery.resolve(target.tv)
                is Target.Manual -> parseEndpoint(target.address, CONTROL_PORT)
            }
            if (endpoint == null) session.report(CastError.UNREACHABLE) else session.connect(endpoint, pin)
        }
    }

    fun connectScanned(content: String) {
        val link = PairingLink.parse(content)
        if (link == null) {
            session.report(CastError.INVALID_CODE)
        } else {
            session.connect(TvEndpoint(link.host, link.port), link.pin)
        }
    }

    fun reportScannerFailure() = session.report(CastError.SCANNER)

    fun disconnect() = session.disconnect()

    fun addMedia(uris: List<String>) = session.addMedia(uris)

    fun show(item: CastItem) = session.show(item)

    fun step(step: Int) {
        val current = state.value
        session.show(current.items.neighbor(current.currentId, step) ?: return)
    }

    fun togglePlayback() {
        val playing = state.value.status?.playing == true
        session.send(if (playing) Message.Pause else Message.Play)
    }

    fun seek(positionMs: Long) = session.send(Message.Seek(positionMs))

    fun stopMedia() = session.stopMedia()

    fun stepVolume(direction: Int) = session.stepVolume(direction)

    fun setVolume(percent: Int) = session.setVolume(percent)

    fun toggleMute() = session.toggleMute()
}
