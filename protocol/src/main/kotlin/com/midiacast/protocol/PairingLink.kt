package com.midiacast.protocol

data class PairingLink(val host: String, val port: Int, val pin: String) {
    fun encode(): String = "$PREFIX$host:$port/$pin"

    companion object {
        private const val PREFIX = "mostra://"
        private val PATTERN = Regex("""mostra://(\d{1,3}(?:\.\d{1,3}){3}):(\d{1,5})/(\d{$PIN_LENGTH})""")

        fun parse(text: String): PairingLink? {
            val (host, port, pin) = PATTERN.matchEntire(text.trim())?.destructured ?: return null
            val number = port.toInt()
            if (number !in 1..65535 || !isPrivate(host)) return null
            return PairingLink(host, number, pin)
        }

        private fun isPrivate(host: String): Boolean {
            val parts = host.split('.').map(String::toInt)
            if (parts.any { it > 255 }) return false
            val (first, second) = parts
            return first == 10 || (first == 172 && second in 16..31) || (first == 192 && second == 168)
        }
    }
}
