package com.example.grupodorna.data.local

import com.example.grupodorna.domain.model.*
import java.io.File
import java.io.InputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

/** App-private, transient files. Call on an IO dispatcher; authorization must include cancellation/context. */
class PrivateDocumentCache(private val directory: File, private val staging: File,
    private val deleteFile: (File) -> Boolean = { it.delete() }) {
    private val lock = Any()
    private var generation = 0L
    private var blocked = false
    private val entries = mutableMapOf<String, CachedDocument>()
    private val generatedName = Regex("[a-f0-9-]{36}\\.(pdf|png|jpg|bin|part)")
    init {
        require(directory.canonicalFile != staging.canonicalFile &&
            !staging.canonicalPath.startsWith(directory.canonicalPath + File.separator))
        directory.mkdirs(); staging.mkdirs(); clear()
    }
    private fun remove(file: File): Boolean = try {
        if (!file.exists()) true else { deleteFile(file); !file.exists() }
    } catch (_: SecurityException) { false } catch (_: IOException) { false }
    private fun purge(root: File): Boolean {
        val files = try { root.listFiles() } catch (_: SecurityException) { null } ?: return false
        var success = true
        files.filter { generatedName.matches(it.name) }.forEach { if (!remove(it)) success = false }
        return success
    }
    internal fun block() = synchronized(lock) { blocked = true; generation++; entries.clear() }
    fun clear() = synchronized(lock) {
        generation++; entries.clear(); blocked = true
        val complete = purge(directory)
        val partial = purge(staging)
        blocked = !complete || !partial
        !blocked
    }
    fun store(spec: DocumentContentSpec, contentType: String?, input: InputStream,
        authorized: () -> Boolean): CachedDocument {
        val epoch = synchronized(lock) { generation }
        val suffix = when (spec.mime) { "application/pdf" -> "pdf"; "image/png" -> "png"; "image/jpeg" -> "jpg"; else -> "bin" }
        val key = UUID.randomUUID().toString()
        val partial = File(staging, "$key.part")
        val completed = File(directory, "$key.$suffix")
        fun checkCurrent() {
            if (!authorized() || synchronized(lock) { blocked || generation != epoch }) throw IOException("Document access expired")
        }
        try {
            var length = 0L
            val hash = input.use { source ->
                if (!spec.isValid() || contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) != spec.mime)
                    throw IOException("Invalid document metadata")
                checkCurrent()
                val digest = MessageDigest.getInstance("SHA-256")
                partial.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        checkCurrent()
                        val read = source.read(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        length += read
                        if (length > spec.maximumBytes || spec.size?.let { length > it } == true) throw IOException("Document too large")
                        digest.update(buffer, 0, read); output.write(buffer, 0, read)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
            if (spec.size?.let { length != it } == true || spec.sha256?.let { hash != it } == true)
                throw IOException("Document integrity mismatch")
            synchronized(lock) {
                checkCurrent()
                if (!partial.renameTo(completed)) throw IOException("Cannot finalize private document")
                return CachedDocument(spec.access, spec.mime, length, completed.name, hash).also { entries[it.token] = it }
            }
        } finally { if (!remove(partial)) block() }
    }
    internal fun fileForOpening(document: CachedDocument, current: DocumentAccess?, authorized: Boolean): File? = synchronized(lock) {
        if (blocked || !authorized || document.access != current || document.mime !in openableDocumentMimes || entries[document.token] != document)
            return null
        File(directory, document.token).takeIf { it.isFile && it.length() == document.size }
    }
}
