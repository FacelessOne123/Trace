package com.traceback.app.data.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based encryption for backup files.
 *
 * Plaintext JSON is encrypted with AES-256-GCM using a key derived from the
 * user's password through PBKDF2-HMAC-SHA256. The result is a JSON envelope
 * that carries the KDF parameters so it can be decrypted on any device.
 */
object BackupCrypto {

    private const val FORMAT = "traceback-encrypted"
    private const val KDF = "PBKDF2WithHmacSHA256"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private const val DEFAULT_ITERATIONS = 210_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128

    @Serializable
    private data class EncryptedBackupEnvelope(
        val format: String = FORMAT,
        val version: Int = VERSION,
        val kdf: String = KDF,
        val iterations: Int,
        val salt: String,
        val iv: String,
        val ciphertext: String
    )

    const val VERSION = 1

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val random = SecureRandom()

    /** Returns true if [text] looks like an encrypted backup envelope. */
    fun isEncrypted(text: String): Boolean {
        val root = try {
            json.parseToJsonElement(text)
        } catch (error: Exception) {
            return false
        }
        return root is JsonObject && root["format"]?.toString()?.contains(FORMAT) == true
    }

    /** Encrypts [plaintext] with [password] and returns the JSON envelope. */
    fun encrypt(plaintext: String, password: CharArray): String {
        require(password.isNotEmpty()) { "Password must not be empty." }

        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt, DEFAULT_ITERATIONS)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(TAG_BITS, iv)
        )
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        return json.encodeToString(
            EncryptedBackupEnvelope.serializer(),
            EncryptedBackupEnvelope(
                iterations = DEFAULT_ITERATIONS,
                salt = salt.toBase64(),
                iv = iv.toBase64(),
                ciphertext = ciphertext.toBase64()
            )
        )
    }

    /**
     * Decrypts an envelope produced by [encrypt].
     *
     * @throws BackupImportException when the password is wrong, the file is
     * corrupted/tampered with, or the envelope format is unsupported.
     */
    fun decrypt(envelopeText: String, password: CharArray): String {
        val envelope = try {
            json.decodeFromString(
                EncryptedBackupEnvelope.serializer(),
                envelopeText
            )
        } catch (error: Exception) {
            throw BackupImportException("This file is not a valid encrypted TraceBack backup.")
        }

        if (envelope.format != FORMAT) {
            throw BackupImportException("This file is not a valid encrypted TraceBack backup.")
        }
        if (envelope.version !in 1..VERSION) {
            throw BackupImportException(
                "This backup was created by a newer version of TraceBack."
            )
        }
        if (envelope.kdf != KDF) {
            throw BackupImportException("Unsupported backup encryption method.")
        }

        return try {
            val salt = envelope.salt.fromBase64()
            val iv = envelope.iv.fromBase64()
            val ciphertext = envelope.ciphertext.fromBase64()
            val key = deriveKey(password, salt, envelope.iterations)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BITS, iv)
            )
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (error: GeneralSecurityException) {
            throw BackupImportException("Incorrect password or corrupted backup.")
        } catch (error: IllegalArgumentException) {
            throw BackupImportException("Incorrect password or corrupted backup.")
        }
    }

    private fun deriveKey(
        password: CharArray,
        salt: ByteArray,
        iterations: Int
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toBase64(): String = Base64.getEncoder().encodeToString(this)

    private fun String.fromBase64(): ByteArray = Base64.getDecoder().decode(this)
}
