package com.midiacast.tv.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.util.Log
import com.midiacast.protocol.ControlServer
import com.midiacast.protocol.Message
import com.midiacast.protocol.PinGuard
import com.midiacast.protocol.SERVICE_TYPE
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TvReceiverImpl(context: Context) : TvReceiver, ControlServer.Listener {
    private val nsd = context.getSystemService(NsdManager::class.java)
    private val guard = PinGuard()
    private val name = Build.MODEL
    private val _state = MutableStateFlow(ReceiverState(name = name, pin = guard.pin))
    private val _commands = MutableSharedFlow<PlayerCommand>(extraBufferCapacity = 16)
    override val state: StateFlow<ReceiverState> = _state.asStateFlow()
    override val commands: SharedFlow<PlayerCommand> = _commands.asSharedFlow()

    private var server: ControlServer? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var mediaBaseUrl = ""
    private var sequence = 0

    override fun start() {
        if (server != null) return
        val control = ControlServer(guard, name, this).apply { start() }
        server = control
        val ip = localAddress()
        _state.update { it.copy(pin = guard.pin, address = ip?.let { host -> "$host:${control.port}" }) }
        register(control.port)
    }

    override fun stop() {
        registration?.let { runCatching { nsd.unregisterService(it) } }
        registration = null
        server?.close()
        server = null
        _state.update { it.copy(connected = false, media = null) }
    }

    override fun dismissMedia() {
        _state.update { it.copy(media = null) }
        server?.send(Message.Stop)
    }

    override fun reportStatus(id: String, positionMs: Long, durationMs: Long, playing: Boolean) {
        server?.send(Message.Status(id, positionMs, durationMs, playing))
    }

    override fun reportFailure(id: String) {
        server?.send(Message.Failed(id))
    }

    override fun onPaired(host: String, mediaPort: Int, token: String) {
        val authority = if (':' in host) "[${host.substringBefore('%')}]" else host
        mediaBaseUrl = "http://$authority:$mediaPort/$token"
        _state.update { it.copy(connected = true, media = null) }
    }

    override fun onMessage(message: Message) {
        when (message) {
            is Message.Load -> {
                if (!message.id.all(Char::isLetterOrDigit)) return
                val media = RemoteMedia(message.id, message.kind, "$mediaBaseUrl/${message.id}", ++sequence)
                _state.update { it.copy(media = media) }
            }

            Message.Play -> _commands.tryEmit(PlayerCommand.Play)
            Message.Pause -> _commands.tryEmit(PlayerCommand.Pause)
            is Message.Seek -> _commands.tryEmit(PlayerCommand.SeekTo(message.positionMs))
            Message.Stop -> _state.update { it.copy(media = null) }
            else -> Unit
        }
    }

    override fun onDisconnected() {
        _state.update { it.copy(connected = false, media = null) }
    }

    override fun onPinChanged(pin: String) {
        _state.update { it.copy(pin = pin) }
    }

    private fun register(port: Int) {
        val info = NsdServiceInfo().apply {
            serviceName = "MidiaCast $name"
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "NSD registration failed: $errorCode")
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registration = listener
        nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
    }

    private fun localAddress(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { it.isSiteLocalAddress }
            ?.hostAddress
    }.getOrNull()

    private companion object {
        const val TAG = "TvReceiver"
    }
}
