package com.traceback.app.data.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    private val plaintext = """{"schemaVersion":1,"exportedAt":1,"items":[]}"""
    private val password = "correct horse".toCharArray()

    @Test
    fun encryptDecryptRoundTrip() {
        val encrypted = BackupCrypto.encrypt(plaintext, password)
        assertEquals(plaintext, BackupCrypto.decrypt(encrypted, password))
    }

    @Test
    fun wrongPasswordFails() {
        val encrypted = BackupCrypto.encrypt(plaintext, password)
        assertThrows(BackupImportException::class.java) {
            BackupCrypto.decrypt(encrypted, "wrong password".toCharArray())
        }
    }

    @Test
    fun tamperedCiphertextFails() {
        val encrypted = BackupCrypto.encrypt(plaintext, password)
        val ciphertext = Json.parseToJsonElement(encrypted)
            .jsonObject["ciphertext"]!!
            .jsonPrimitive
            .content
        val tampered = if (ciphertext.first() == 'A') {
            "B" + ciphertext.drop(1)
        } else {
            "A" + ciphertext.drop(1)
        }

        assertThrows(BackupImportException::class.java) {
            BackupCrypto.decrypt(encrypted.replaceFirst(ciphertext, tampered), password)
        }
    }

    @Test
    fun detectsEncryptedEnvelope() {
        val encrypted = BackupCrypto.encrypt(plaintext, password)
        assertTrue(BackupCrypto.isEncrypted(encrypted))
        assertFalse(BackupCrypto.isEncrypted(plaintext))
        assertFalse(BackupCrypto.isEncrypted("not json"))
    }
}
