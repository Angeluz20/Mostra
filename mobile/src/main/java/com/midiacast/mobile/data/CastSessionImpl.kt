package com.midiacast.mobile.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import com.midiacast.mobile.CastService
import com.midiacast.protocol.ControlClient
import com.midiacast.protocol.MediaServer
import com.midiacast.protocol.MediaSource
import com.midiacast.protocol.Message
import com.midiacast.protocol.RejectReason
import com.midiacast.protocol.randomToken
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CastSessionImpl(
    private val context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CastSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(CastState())
    override val state: StateFlow<CastState> = _state.asStateFlow()

    private var client: ControlClient? = null
    private var server: MediaServer? = null
    private var connecting: Job? = null
    override fun connect(endpoint: TvEndpoint, pin: String) {
        disconnect()
        _state.update { it.copy(link = Link.Connecting, error = null) }
        connecting = scope.launch(io) {
            val token = randomToken()
            var tvHost: String? = null
            val media = MediaServer(token, ::source) { tvHost }.apply { start() }
            val result = ControlClient.connect(endpoint.host, endpoint.port, pin, media.port, token)
            if (result is ControlClient.Result.Connected) tvHost = result.client.tvHost
            launch(Dispatchers.Main) { onResult(result, media) }.invokeOnCompletion { cause ->
                if (cause != null) {
                    media.close()
                    (result as? ControlClient.Result.Connected)?.client?.close()
                }
            }
            ensureActive()
        }
    }

    private fun onResult(result: ControlClient.Result, media: MediaServer) {
        when (result) {
            is ControlClient.Result.Connected -> {
                val connected = result.client
                client = connected
                server = media
                _state.update { it.copy(link = Link.Connected(connected.tvName)) }
                connected.listen(
                    onMessage = { message -> scope.launch { onMessage(connected, message) } },
                    onLost = { scope.launch { onLost(connected) } },
                )
                connected.send(Message.VolumeQuery)
                startService()
            }

            is ControlClient.Result.Refused -> fail(media, result.reason.toError())
            ControlClient.Result.Unreachable -> fail(media, CastError.UNREACHABLE)
        }
    }

    private fun fail(media: MediaServer, error: CastError) {
        media.close()
        _state.update { it.copy(link = Link.Disconnected, error = error) }
    }

    private fun onMessage(source: ControlClient, message: Message) {
        if (client !== source) return
        when (message) {
            is Message.Status -> _state.update {
                if (it.currentId == message.id) it.copy(status = message) else it
            }

            is Message.Volume -> _state.update { it.copy(volume = message) }
            is Message.Failed -> _state.update { it.copy(error = CastError.PLAYBACK) }
            Message.Stop -> _state.update { it.copy(currentId = null, status = null) }
            else -> Unit
        }
    }

    private fun onLost(source: ControlClient) {
        if (client !== source) return
        disconnect()
        _state.update { it.copy(error = CastError.LOST) }
    }

    override fun disconnect() {
        connecting?.cancel()
        client?.close()
        server?.close()
        client = null
        server = null
        _state.update {
            it.copy(
                link = Link.Disconnected,
                currentId = null,
                status = null,
                error = null,
                volume = null,
            )
        }
    }

    override fun report(error: CastError) {
        _state.update { it.copy(error = error) }
    }

    override fun addMedia(uris: List<String>) {
        scope.launch(io) {
            val added = uris.mapNotNull(::describe)
            _state.update { state ->
                state.copy(items = (state.items + added).distinctBy { it.uri })
            }
        }
    }

    override fun show(item: CastItem) {
        _state.update { it.copy(currentId = item.id, status = null, error = null) }
        client?.send(Message.Load(item.id))
    }

    override fun send(command: Message) {
        client?.send(command)
    }

    override fun stopMedia() {
        _state.update { it.copy(currentId = null, status = null) }
        client?.send(Message.Stop)
    }

    override fun stepVolume(direction: Int) {
        client?.send(Message.VolumeStep(direction))
    }

    override fun setVolume(percent: Int) {
        client?.send(Message.VolumeSet(percent))
    }

    override fun toggleMute() {
        client?.send(Message.VolumeMute)
    }

    private fun startService() {
        try {
            ContextCompat.startForegroundService(context, Intent(context, CastService::class.java))
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Foreground service not allowed", e)
        }
    }

    private fun describe(uriText: String): CastItem? {
        val uri = Uri.parse(uriText)
        val mime = context.contentResolver.getType(uri) ?: return null
        if (!mime.startsWith("video/")) return null
        val size = try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use {
                if (it.length >= 0) it.length else it.parcelFileDescriptor.statSize
            }
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }
        if (size == null || size <= 0) return null
        return CastItem(UUID.randomUUID().toString().replace("-", ""), uriText, mime, size)
    }

    private fun source(id: String): MediaSource? {
        val item = _state.value.items.firstOrNull { it.id == id } ?: return null
        return object : MediaSource {
            override val mimeType = item.mimeType
            override val size = item.size

            override fun open(offset: Long): InputStream {
                val descriptor = context.contentResolver.openAssetFileDescriptor(Uri.parse(item.uri), "r")
                    ?: throw FileNotFoundException(item.id)
                val stream = descriptor.createInputStream()
                var remaining = offset
                while (remaining > 0) {
                    val skipped = stream.skip(remaining)
                    if (skipped <= 0) break
                    remaining -= skipped
                }
                return stream
            }
        }
    }

    private fun RejectReason.toError() = when (this) {
        RejectReason.WRONG_PIN -> CastError.WRONG_PIN
        RejectReason.LOCKED -> CastError.LOCKED
        RejectReason.INCOMPATIBLE -> CastError.INCOMPATIBLE
    }

    private companion object {
        const val TAG = "CastSession"
    }
}
