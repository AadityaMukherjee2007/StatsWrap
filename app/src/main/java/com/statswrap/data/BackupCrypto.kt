package com.statswrap.data

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM encryption for exportable backups.
 *
 * Wire format ("SWENCv1 envelope"):
 *
 *     "SWENCv1" || base64( salt[16] || iv[12] || ciphertext+tag )
 *
 * The passphrase is stretched with PBKDF2-HMAC-SHA256, 100k
 * iterations, into a 256-bit AES key. Each export uses a fresh
 * random 16-byte salt and 12-byte IV so the same passphrase can
 * safely encrypt multiple backups. GCM's authentication tag (128
 * bits) is appended to the ciphertext by the JCE provider.
 *
 * Privacy promise: the user's data never leaves the device, and
 * any export they choose to share is unreadable without the
 * passphrase they kept locally.
 */
object BackupCrypto {

    private const val VERSION_PREFIX = "SWENCv1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_ALGORITHM = "AES"
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH = 12          // bytes (96 bits) — GCM standard
    private const val SALT_LENGTH = 16        // bytes
    private const val KEY_LENGTH_BITS = 256   // AES-256
    private const val PBKDF2_ITERATIONS = 100_000

    private val secureRandom = SecureRandom()

    /**
     * Encrypt [plaintext] with [passphrase]. Returns the SWENCv1
     * envelope as a base64 string suitable for writing to a file or
     * sharing.
     */
    fun encrypt(plaintext: String, passphrase: String): String {
        require(passphrase.isNotEmpty()) { "Passphrase must not be empty" }

        val salt = ByteArray(SALT_LENGTH).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LENGTH).also { secureRandom.nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(salt.size + iv.size + ciphertext.size).apply {
            System.arraycopy(salt, 0, this, 0, salt.size)
            System.arraycopy(iv, 0, this, salt.size, iv.size)
            System.arraycopy(ciphertext, 0, this, salt.size + iv.size, ciphertext.size)
        }
        val b64 = Base64.getEncoder().encodeToString(combined)
        return VERSION_PREFIX + b64
    }

    /**
     * Decrypt an SWENCv1 envelope back to its plaintext. Throws
     * [IllegalArgumentException] if the envelope is malformed or
     * [javax.crypto.AEADBadTagException] if the passphrase is wrong
     * (the GCM tag check is the integrity guarantee).
     */
    fun decrypt(envelope: String, passphrase: String): String {
        require(envelope.startsWith(VERSION_PREFIX)) {
            "Not an SWENCv1 envelope"
        }
        val combined = Base64.getDecoder().decode(
            envelope.substring(VERSION_PREFIX.length)
        )
        require(combined.size > SALT_LENGTH + IV_LENGTH) {
            "Envelope too short"
        }

        val salt = combined.copyOfRange(0, SALT_LENGTH)
        val iv = combined.copyOfRange(SALT_LENGTH, SALT_LENGTH + IV_LENGTH)
        val ciphertext = combined.copyOfRange(SALT_LENGTH + IV_LENGTH, combined.size)
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plaintext = cipher.doFinal(ciphertext)
        return String(plaintext, Charsets.UTF_8)
    }

    /**
     * Stretches a passphrase into a 256-bit AES key using PBKDF2.
     * Public for testability — tests can pin deterministic salts.
     */
    fun deriveKey(passphrase: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(
            passphrase.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            KEY_LENGTH_BITS
        )
        val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        // Zero out the char array copy PBEKeySpec holds onto.
        spec.clearPassword()
        return SecretKeySpec(keyBytes, KEY_ALGORITHM)
    }
}
