package com.heatpumper.deutschapp.domain

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** PIN des Erwachsenen: gespeichert wird nur ein Hash mit Salz. */
object Pin {
    val LENGTH = 4..8
    const val MAX_FAILURES = 5
    const val LOCK_MILLIS = 60_000L

    fun isValid(pin: String) = pin.length in LENGTH && pin.all { it in '0'..'9' }

    fun hash(pin: String, salt: ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }): String =
        salt.hex() + ":" + derive(pin, salt).hex()

    fun matches(pin: String, stored: String): Boolean {
        val (salt, hash) = stored.split(":").map { it.unhex() }
        return MessageDigest.isEqual(derive(pin, salt), hash)
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pin.toCharArray(), salt, 10_000, 256)).encoded

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private fun String.unhex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
