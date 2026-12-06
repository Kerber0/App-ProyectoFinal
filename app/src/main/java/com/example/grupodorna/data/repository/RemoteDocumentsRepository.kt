package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.local.PrivateDocumentCache
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.DocumentsRepository
import kotlinx.coroutines.*
import javax.inject.Inject

class RemoteDocumentsRepository @Inject constructor(private val api: ApiService, private val cache: PrivateDocumentCache) : DocumentsRepository {
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private val DocumentSource.pathType get() = if (this == DocumentSource.QUOTE_FILES) "presupuestos" else "obras"
    private val WorkDocumentOrder.sort get() = when(this) {
        WorkDocumentOrder.ID_ASC -> "id,asc"; WorkDocumentOrder.ID_DESC -> "id,desc"
        WorkDocumentOrder.NAME_ASC -> "nombre,asc"; WorkDocumentOrder.NAME_DESC -> "nombre,desc"
        WorkDocumentOrder.DATE_ASC -> "fecha,asc"; WorkDocumentOrder.DATE_DESC -> "fecha,desc"
    }
    private fun validTime(value: String, local: Boolean): Boolean {
        val pattern = if (local) "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}"
            else "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]+)?(Z|[+-][0-9]{2}:[0-9]{2})"
        if (!Regex(pattern).matches(value) || !validEmployeeDate(value.take(10))) return false
        if (value.substring(11,13).toInt() > 23 || value.substring(14,16).toInt() > 59 || value.substring(17,19).toInt() > if (local) 59 else 60) return false
        if (!local && !value.endsWith('Z')) {
            val offset = value.takeLast(5)
            if (offset.take(2).toInt() > 23 || offset.takeLast(2).toInt() > 59) return false
        }
        return true
    }
    private fun WorkDocumentDto.summary(context: DocumentContext): DocumentSummary? =
        if (obraId == context.resourceId && validTime(fechaSubida, true))
            WorkDocument(id, obraId, nombre, tipo, fechaSubida).asDocumentSummary(context) else null
    private fun FileDocumentDto.summary(context: DocumentContext): DocumentSummary? {
        val row = DocumentSummary(context, id, nombre, mime, fecha)
        return row.takeIf { it.matches(context) && autorId > 0 && validTime(fecha, false) &&
            DocumentContentSpec(DocumentAccess(1, context, id), mime, tamano, sha256).isValid() }
    }
    private fun <T> DirectoryPageDto<T>.valid(page: Int, id: (T) -> Long): Boolean =
        this.page == page && size == 20 && totalElements >= 0 && totalPages == totalElements / 20 + (if (totalElements % 20 > 0) 1 else 0) &&
            items.size == (totalElements - page.toLong() * 20).coerceIn(0,20).toInt() &&
            items.all { id(it) > 0 } && items.map(id).distinct().size == items.size
    override suspend fun list(query: DocumentQuery): ApiResult<DirectoryPage<DocumentSummary>> {
        val context = query.context
        if (!context.isValid() || query.page !in 0..100000 || query.query.length > 100 ||
            context.source != DocumentSource.WORK_DOCUMENTS && query.query.isNotEmpty()) return invalid()
        return if (context.source == DocumentSource.WORK_DOCUMENTS) {
            when (val result = api.execute(DocumentsApi::class.java) { workList(context.companyId, context.resourceId, query.page, 20, query.order.sort, query.query.takeIf { it.isNotEmpty() }) }) {
                is ApiResult.Failure -> result
                ApiResult.NoContent -> invalid()
                is ApiResult.Success -> {
                    val page = result.data
                    if (!page.valid(query.page) { it.id } || page.sort != query.order.sort) return invalid()
                    val rows = page.items.map { it.summary(context) ?: return invalid() }
                    ApiResult.Success(DirectoryPage(rows, page.page, page.page < 100000 && page.page.toLong()+1 < page.totalPages))
                }
            }
        } else when (val result = api.execute(DocumentsApi::class.java) { files(context.companyId, context.source.pathType, context.resourceId, query.page, 20) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> {
                val page = result.data
                if (!page.valid(query.page) { it.id }) return invalid()
                val rows = page.items.map { it.summary(context) ?: return invalid() }
                ApiResult.Success(DirectoryPage(rows, page.page, page.page < 100000 && page.page.toLong()+1 < page.totalPages))
            }
        }
    }
    override suspend fun metadata(access: DocumentAccess, expected: DocumentSummary): ApiResult<DocumentContentSpec> {
        val context = access.context
        if (!access.isValid() || !expected.matches(context) || expected.id != access.documentId) return invalid()
        return if (context.source == DocumentSource.WORK_DOCUMENTS) {
            when (val result = api.execute(DocumentsApi::class.java) { workMetadata(context.companyId, context.resourceId, access.documentId) }) {
                is ApiResult.Failure -> result
                ApiResult.NoContent -> invalid()
                is ApiResult.Success -> if (result.data.summary(context) != expected) invalid()
                    else ApiResult.Success(DocumentContentSpec(access, "application/octet-stream"))
            }
        } else when (val result = api.execute(DocumentsApi::class.java) { fileMetadata(context.companyId, context.source.pathType, context.resourceId, access.documentId) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> if (result.data.summary(context) != expected) invalid()
                else ApiResult.Success(DocumentContentSpec(access, result.data.mime, result.data.tamano, result.data.sha256))
        }
    }
    override suspend fun download(access: DocumentAccess, expected: DocumentSummary, authorized: () -> Boolean): ApiResult<CachedDocument> = withContext(Dispatchers.IO) {
        if (!authorized()) return@withContext invalid()
        val spec = when(val meta = metadata(access, expected)) {
            is ApiResult.Failure -> return@withContext meta
            ApiResult.NoContent -> return@withContext invalid()
            is ApiResult.Success -> meta.data
        }
        if (!authorized()) return@withContext invalid()
        val context = access.context
        when (val result = api.execute(DocumentsApi::class.java) {
            if (context.source == DocumentSource.WORK_DOCUMENTS) workContent(context.companyId, context.resourceId, access.documentId)
            else fileContent(context.companyId, context.source.pathType, context.resourceId, access.documentId)
        }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.use { body ->
                val length = body.contentLength().takeIf { it >= 0 }
                if (length != null && (length > spec.maximumBytes || spec.size?.let { it != length } == true)) return@use invalid()
                val coroutine = currentCoroutineContext()
                try { ApiResult.Success(cache.store(if (context.source == DocumentSource.WORK_DOCUMENTS) spec.copy(size = length) else spec,
                    body.contentType()?.toString(), body.byteStream()) { coroutine.ensureActive(); authorized() }) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { invalid() }
            }
        }
    }
}
