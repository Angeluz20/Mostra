package com.midiacast.protocol

import java.io.InputStream
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val SERVICE_TYPE = "_midiacast._tcp."
const val CONTROL_PORT = 47800
const val PROTOCOL_VERSION = 4
const val PIN_LENGTH = 6
private const val MAX_LINE_BYTES = 64 * 1024

@Serializable
enum class RejectReason { WRONG_PIN, LOCKED, INCOMPATIBLE }

@Serializable
sealed interface Message {
    @Serializable
    @SerialName("hello")
    data class Hello(val version: Int, val pin: String, val mediaPort: Int, val token: String) : Message

    @Serializable
    @SerialName("load")
    data class Load(val id: String) : Message

    @Serializable
    @SerialName("play")
    data object Play : Message

    @Serializable
    @SerialName("pause")
    data object Pause : Message

    @Serializable
    @SerialName("seek")
    data class Seek(val positionMs: Long) : Message

    @Serializable
    @SerialName("stop")
    data object Stop : Message

    @Serializable
    @SerialName("ping")
    data object Ping : Message

    @Serializable
    @SerialName("accepted")
    data class Accepted(val tvName: String) : Message

    @Serializable
    @SerialName("rejected")
    data class Rejected(val reason: RejectReason) : Message

    @Serializable
    @SerialName("status")
    data class Status(
        val id: String,
        val positionMs: Long,
        val durationMs: Long,
        val playing: Boolean,
    ) : Message

    @Serializable
    @SerialName("failed")
    data class Failed(val id: String) : Message

    @Serializable
    @SerialName("volume_query")
    data object VolumeQuery : Message

    @Serializable
    @SerialName("volume_step")
    data class VolumeStep(val direction: Int) : Message

    @Serializable
    @SerialName("volume_set")
    data class VolumeSet(val percent: Int) : Message

    @Serializable
    @SerialName("volume_mute")
    data object VolumeMute : Message

    @Serializable
    @SerialName("volume")
    data class Volume(val percent: Int, val muted: Boolean) : Message
}

object MessageCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(message: Message): ByteArray =
        (json.encodeToString(Message.serializer(), message) + "\n").toByteArray(Charsets.UTF_8)

    fun read(input: InputStream): Message? {
        val line = readLine(input) ?: return null
        return runCatching { json.decodeFromString(Message.serializer(), line) }.getOrNull()
    }
}

internal fun readLine(input: InputStream, limit: Int = MAX_LINE_BYTES): String? {
    val buffer = java.io.ByteArrayOutputStream()
    while (buffer.size() <= limit) {
        val byte = input.read()
        if (byte == -1) return null
        if (byte == '\n'.code) return buffer.toString("UTF-8").trimEnd('\r')
        buffer.write(byte)
    }
    return null
}
