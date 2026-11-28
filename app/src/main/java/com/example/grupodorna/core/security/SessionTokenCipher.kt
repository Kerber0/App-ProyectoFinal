package com.example.grupodorna.core.security

import com.example.grupodorna.domain.model.SessionTokens
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

internal class SessionTokenCipher(private val keys: SessionKeyProvider) {
    fun encrypt(tokens: SessionTokens): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use {
            it.writeUTF(tokens.accessToken)
            it.writeUTF(tokens.refreshToken)
        }
        val plaintext = output.toByteArray()
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            // The provider generates a fresh IV; do not supply/reuse one for encryption.
            cipher.init(Cipher.ENCRYPT_MODE, keys.getOrCreateKey())
            cipher.updateAAD(AAD)
            require(cipher.iv.size == IV_BYTES)
            byteArrayOf(VERSION) + cipher.iv + cipher.doFinal(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    fun decrypt(record: ByteArray): SessionTokens {
        if (record.size < 1 + IV_BYTES + TAG_BYTES || record[0] != VERSION) {
            throw GeneralSecurityException("Invalid session record")
        }
        val key = keys.existingKey() ?: throw GeneralSecurityException("Session key unavailable")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BYTES * 8, record.copyOfRange(1, 1 + IV_BYTES)))
        cipher.updateAAD(AAD)
        val plaintext = cipher.doFinal(record, 1 + IV_BYTES, record.size - 1 - IV_BYTES)
        return try {
            DataInputStream(ByteArrayInputStream(plaintext)).use { input ->
                val tokens = SessionTokens(input.readUTF(), input.readUTF())
                if (input.available() != 0) throw GeneralSecurityException("Invalid session record")
                tokens
            }
        } finally {
            plaintext.fill(0)
        }
    }

    fun deleteKey() = keys.deleteKey()

    private companion object {
        const val VERSION: Byte = 1
        const val IV_BYTES = 12
        const val TAG_BYTES = 16
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        val AAD = "DORNA_SESSION_V1".toByteArray(Charsets.UTF_8)
    }
}
