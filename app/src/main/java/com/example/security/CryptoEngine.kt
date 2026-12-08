package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

interface MasterKeyProvider {
    fun getOrCreateKey(): SecretKey
}

class AndroidKeystoreMasterKeyProvider(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : MasterKeyProvider {

    override fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) {
            return existing
        }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "premam_endeavor_bms_aes_key"
    }
}

object AesGcmEnvelope {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val ENVELOPE_VERSION: Byte = 1
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BITS = 128

    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: ByteArray, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        val buffer = ByteBuffer.allocate(1 + 1 + iv.size + ciphertext.size)
        buffer.put(ENVELOPE_VERSION)
        buffer.put(iv.size.toByte())
        buffer.put(iv)
        buffer.put(ciphertext)
        return buffer.array()
    }

    fun decrypt(payload: ByteArray, key: SecretKey): ByteArray {
        require(payload.size > 4) { "Encrypted payload is too small or corrupted." }
        val buffer = ByteBuffer.wrap(payload)
        val version = buffer.get()
        require(version == ENVELOPE_VERSION) { "Unsupported encryption envelope version: $version" }
        val ivLength = buffer.get().toInt() and 0xFF
        require(ivLength in 12..16 && buffer.remaining() > ivLength) { "Invalid GCM IV length." }
        val iv = ByteArray(ivLength)
        buffer.get(iv)
        val ciphertext = ByteArray(buffer.remaining())
        buffer.get(ciphertext)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        return cipher.doFinal(ciphertext)
    }

    fun generateRandomBytes(length: Int): ByteArray {
        val out = ByteArray(length)
        secureRandom.nextBytes(out)
        return out
    }
}

class BackupCryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)

object BackupCrypto {
    private val MAGIC = byteArrayOf('P'.code.toByte(), 'M'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte(), '1'.code.toByte())
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 120_000
    private const val AES_KEY_BITS = 256
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun validatePassphrase(passphrase: String): String? {
        return when {
            passphrase.length < 6 -> "Passphrase must be at least 6 characters."
            passphrase.isBlank() -> "Passphrase cannot be blank whitespace."
            else -> null
        }
    }

    fun encryptBackup(plaintextJson: ByteArray, passphrase: String): ByteArray {
        val error = validatePassphrase(passphrase)
        if (error != null) throw BackupCryptoException(error)

        val salt = AesGcmEnvelope.generateRandomBytes(SALT_BYTES)
        val iv = AesGcmEnvelope.generateRandomBytes(IV_BYTES)
        val key = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextJson)

        val buffer = ByteBuffer.allocate(MAGIC.size + SALT_BYTES + IV_BYTES + ciphertext.size)
        buffer.put(MAGIC)
        buffer.put(salt)
        buffer.put(iv)
        buffer.put(ciphertext)
        return buffer.array()
    }

    fun decryptBackup(encryptedBytes: ByteArray, passphrase: String): ByteArray {
        if (passphrase.isEmpty()) {
            throw BackupCryptoException("Enter the backup passphrase to decrypt this file.")
        }
        val minSize = MAGIC.size + SALT_BYTES + IV_BYTES + 16
        if (encryptedBytes.size < minSize) {
            throw BackupCryptoException("Selected file is not a valid Premam Endeavor encrypted backup.")
        }

        val buffer = ByteBuffer.wrap(encryptedBytes)
        val magic = ByteArray(MAGIC.size)
        buffer.get(magic)
        if (!magic.contentEquals(MAGIC)) {
            throw BackupCryptoException("Unrecognized backup header. Please select a .pmbk encrypted backup file.")
        }

        val salt = ByteArray(SALT_BYTES)
        buffer.get(salt)
        val iv = ByteArray(IV_BYTES)
        buffer.get(iv)
        val ciphertext = ByteArray(buffer.remaining())
        buffer.get(ciphertext)

        return try {
            val key = deriveAesKey(passphrase, salt)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (ex: Exception) {
            throw BackupCryptoException("Incorrect passphrase or tampered backup file.", ex)
        }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, AES_KEY_BITS)
        return try {
            val encoded = factory.generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
