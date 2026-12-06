package com.example.grupodorna.domain.model

data class CachedDocument internal constructor(val access: DocumentAccess, val mime: String,
    val size: Long, internal val token: String, val sha256: String)
enum class DocumentOpenResult { OPENED, NO_COMPATIBLE_APP, UNAVAILABLE }
data class DocumentAccess(val userId: Long, val context: DocumentContext, val documentId: Long) {
    fun isValid() = userId > 0 && context.isValid() && documentId > 0 &&
        (context.source != DocumentSource.WORK_DOCUMENTS || documentId <= Int.MAX_VALUE)
}
data class DocumentContentSpec(val access: DocumentAccess, val mime: String,
    val size: Long? = null, val sha256: String? = null) {
    val maximumBytes: Long get() = if (access.context.source == DocumentSource.WORK_DOCUMENTS) 10L * 1024 * 1024 else 5L * 1024 * 1024
    fun isValid() = access.isValid() && if (access.context.source == DocumentSource.WORK_DOCUMENTS)
        mime == "application/octet-stream" && size?.let { it in 0..maximumBytes } != false && sha256 == null
        else mime in openableDocumentMimes && size != null && size in 1..maximumBytes && sha256?.matches(Regex("[a-f0-9]{64}")) == true
}
val openableDocumentMimes = setOf("application/pdf", "image/png", "image/jpeg")
