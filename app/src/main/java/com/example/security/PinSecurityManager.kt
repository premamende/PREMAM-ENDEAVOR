package com.example.security

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.ceil

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class InvalidPin(val remainingAttempts: Int) : PinVerifyResult
    data class LockedOut(val remainingSeconds: Int) : PinVerifyResult
}

class PinSecurityManager(
    private val prefs: SharedPreferences,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    constructor(
        context: Context,
        clockMs: () -> Long = { System.currentTimeMillis() }
    ) : this(
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        clockMs = clockMs
    )

    fun hasPinConfigured(): Boolean {
        val hash = prefs.getString(KEY_PIN_HASH, null)
        val salt = prefs.getString(KEY_PIN_SALT, null)
        return !hash.isNullOrBlank() && !salt.isNullOrBlank()
    }

    fun isBiometricEnabled(): Boolean {
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun getInactivityTimeoutSeconds(): Int {
        return prefs.getInt(KEY_INACTIVITY_TIMEOUT_SEC, DEFAULT_TIMEOUT_SECONDS)
    }

    fun setInactivityTimeoutSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(30, 3600)
        prefs.edit().putInt(KEY_INACTIVITY_TIMEOUT_SEC, clamped).apply()
    }

    fun getRemainingLockoutSeconds(): Int {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        val diff = until - clockMs()
        return if (diff > 0L) ceil(diff / 1000.0).toInt().coerceAtLeast(1) else 0
    }

    fun setupPin(pin: String): String? {
        validatePinFormat(pin)?.let { return it }
        saveSaltedHash(pin)
        resetFailures()
        return null
    }

    fun verifyPin(pin: String): PinVerifyResult {
        val lockedRemaining = getRemainingLockoutSeconds()
        if (lockedRemaining > 0) {
            return PinVerifyResult.LockedOut(lockedRemaining)
        }

        val expectedHashHex = prefs.getString(KEY_PIN_HASH, null)
        val saltHex = prefs.getString(KEY_PIN_SALT, null)
        if (expectedHashHex.isNullOrBlank() || saltHex.isNullOrBlank()) {
            return PinVerifyResult.InvalidPin(MAX_FAILED_ATTEMPTS)
        }

        val salt = fromHex(saltHex)
        val expectedHash = fromHex(expectedHashHex)
        val candidateHash = hashPin(pin, salt)

        return if (MessageDigest.isEqual(expectedHash, candidateHash)) {
            resetFailures()
            PinVerifyResult.Success
        } else {
            val nextFailures = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            if (nextFailures >= MAX_FAILED_ATTEMPTS) {
                val until = clockMs() + COOLDOWN_MILLIS
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL_MS, until)
                    .apply()
                PinVerifyResult.LockedOut((COOLDOWN_MILLIS / 1000L).toInt())
            } else {
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, nextFailures).apply()
                PinVerifyResult.InvalidPin(MAX_FAILED_ATTEMPTS - nextFailures)
            }
        }
    }

    fun changePin(currentPin: String, newPin: String): String? {
        validatePinFormat(newPin)?.let { return it }
        if (currentPin == newPin) {
            return "New PIN must be different from your current PIN."
        }
        return when (val verify = verifyPin(currentPin)) {
            PinVerifyResult.Success -> {
                saveSaltedHash(newPin)
                resetFailures()
                null
            }
            is PinVerifyResult.InvalidPin ->
                "Current PIN is incorrect (${verify.remainingAttempts} attempt(s) left)."
            is PinVerifyResult.LockedOut ->
                "Too many incorrect attempts. Try again in ${verify.remainingSeconds}s."
        }
    }

    fun resetFailuresOnBiometricSuccess() {
        resetFailures()
    }

    private fun saveSaltedHash(pin: String) {
        val salt = AesGcmEnvelope.generateRandomBytes(SALT_BYTES)
        val hash = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, toHex(salt))
            .putString(KEY_PIN_HASH, toHex(hash))
            .apply()
    }

    private fun resetFailures() {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            .apply()
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun toHex(bytes: ByteArray): String =
        bytes.joinToString("") { b -> "%02x".format(b) }

    private fun fromHex(hex: String): ByteArray {
        val clean = hex.trim()
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return out
    }

    companion object {
        private const val PREFS_NAME = "premam_security_prefs"
        private const val KEY_PIN_HASH = "pin_hash_v1"
        private const val KEY_PIN_SALT = "pin_salt_v1"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_INACTIVITY_TIMEOUT_SEC = "inactivity_timeout_sec"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL_MS = "lockout_until_ms"

        const val DEFAULT_TIMEOUT_SECONDS = 120
        const val MAX_FAILED_ATTEMPTS = 5
        const val COOLDOWN_MILLIS = 30_000L
        private const val SALT_BYTES = 16
        private const val PBKDF2_ITERATIONS = 100_000
        private const val HASH_BITS = 256

        fun validatePinFormat(pin: String): String? {
            if (pin.length !in 4..8 || !pin.all { it.isDigit() }) {
                return "PIN must be 4 to 8 numeric digits."
            }
            if (pin.toSet().size == 1) {
                return "Avoid repeating a single digit for your PIN."
            }
            return null
        }
    }
}
