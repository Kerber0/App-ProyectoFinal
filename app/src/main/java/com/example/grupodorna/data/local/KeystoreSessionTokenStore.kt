package com.example.grupodorna.data.local

import android.content.Context
import android.util.AtomicFile
import com.example.grupodorna.core.security.SessionTokenCipher
import com.example.grupodorna.domain.model.SessionTokens
import com.example.grupodorna.domain.repository.SecureSessionStorageException
import com.example.grupodorna.domain.repository.SessionTokenStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class KeystoreSessionTokenStore @Inject constructor(
    @ApplicationContext context: Context,
    private val cipher: SessionTokenCipher
) : SessionTokenStore {
    private val file = File(context.noBackupFilesDir, "session/tokens.v1")
    private val atomicFile = AtomicFile(file)
    private val mutex = Mutex()

    override suspend fun read(): SessionTokens? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!file.exists() && !File(file.path + ".bak").exists()) return@withLock null
            try {
                atomicFile.openRead().use { input ->
                    if (input.channel.size() > MAX_RECORD_BYTES) throw IOException()
                    cipher.decrypt(input.readBytes())
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                // Invalid/unreadable credentials must never produce an authenticated session.
                try { eraseRecord() } catch (_: Exception) { /* Read remains failed closed. */ }
                throw SecureSessionStorageException()
            }
        }
    }

    override suspend fun write(tokens: SessionTokens) = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val encrypted = cipher.encrypt(tokens)
                if (encrypted.size > MAX_RECORD_BYTES) throw IOException()
                if (!file.parentFile!!.isDirectory && !file.parentFile!!.mkdirs()) throw IOException()
                val stream = atomicFile.startWrite()
                try {
                    stream.write(encrypted)
                    atomicFile.finishWrite(stream)
                } catch (exception: Exception) {
                    atomicFile.failWrite(stream)
                    throw exception
                }
                if (!atomicFile.openRead().use { it.readBytes() }.contentEquals(encrypted)) throw IOException()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                throw SecureSessionStorageException()
            }
        }
    }

    override suspend fun clear() = withContext(NonCancellable + Dispatchers.IO) {
        mutex.withLock {
            try {
                eraseRecord()
            } catch (_: Exception) {
                throw SecureSessionStorageException()
            }
        }
    }

    private fun eraseRecord() {
        try {
            cipher.deleteKey()
        } finally {
            atomicFile.delete()
            if (listOf(file, File(file.path + ".bak"), File(file.path + ".new")).any { it.exists() }) {
                throw IOException()
            }
        }
    }

    private companion object { const val MAX_RECORD_BYTES = 256 * 1024 }
}
