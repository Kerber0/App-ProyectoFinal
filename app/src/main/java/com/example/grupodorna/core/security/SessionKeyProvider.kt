package com.example.grupodorna.core.security

import javax.crypto.SecretKey

internal interface SessionKeyProvider {
    fun existingKey(): SecretKey?
    fun getOrCreateKey(): SecretKey
    fun deleteKey()
}
