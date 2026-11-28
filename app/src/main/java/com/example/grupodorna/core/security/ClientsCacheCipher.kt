package com.example.grupodorna.core.security

import com.example.grupodorna.data.local.CLIENTS_CACHE_MAX_BYTES
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/** A separate key alias and envelope from session tokens. Metadata is authenticated, not encrypted. */
internal class ClientsCacheCipher(private val keys: SessionKeyProvider) {
    fun encrypt(plaintext: ByteArray, metadata: ByteArray): ByteArray {
        require(plaintext.size <= CLIENTS_CACHE_MAX_BYTES - OVERHEAD)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,keys.getOrCreateKey())
        cipher.updateAAD(metadata)
        require(cipher.iv.size==12)
        return byteArrayOf(1)+cipher.iv+cipher.doFinal(plaintext)
    }
    fun decrypt(record: ByteArray, metadata: ByteArray): ByteArray {
        if(record.size !in OVERHEAD..CLIENTS_CACHE_MAX_BYTES || record[0]!=1.toByte())
            throw GeneralSecurityException("Invalid cache envelope")
        val key=keys.existingKey() ?: throw GeneralSecurityException("Cache key unavailable")
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,record.copyOfRange(1,13)))
        cipher.updateAAD(metadata)
        return cipher.doFinal(record,13,record.size-13)
    }
    fun clearKey() = keys.deleteKey()
    private companion object { const val OVERHEAD=1+12+16 }
}
