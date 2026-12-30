package com.midiacast.protocol

import java.security.MessageDigest
import java.security.SecureRandom

class PinGuard(
    private val clock: () -> Long = System::currentTimeMillis,
    private val generate: () -> String = ::randomPin,
    private val maxAttempts: Int = 5,
    private val lockMillis: Long = 30_000,
) {
    var pin: String = generate()
        private set

    private var failures = 0
    private var lockedUntil = 0L

    @Synchronized
    fun check(candidate: String): RejectReason? {
        if (clock() < lockedUntil) return RejectReason.LOCKED
        if (MessageDigest.isEqual(pin.toByteArray(), candidate.toByteArray())) {
            failures = 0
            return null
        }
        failures++
        if (failures >= maxAttempts) {
            failures = 0
            lockedUntil = clock() + lockMillis
            pin = generate()
        }
        return RejectReason.WRONG_PIN
    }
}

private fun randomPin(): String =
    SecureRandom().nextInt(1_000_000).toString().padStart(PIN_LENGTH, '0')

fun randomToken(): String =
    ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
