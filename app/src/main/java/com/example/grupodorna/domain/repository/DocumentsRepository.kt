package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface DocumentsRepository {
    suspend fun list(query: DocumentQuery): ApiResult<DirectoryPage<DocumentSummary>>
    suspend fun metadata(access: DocumentAccess, expected: DocumentSummary): ApiResult<DocumentContentSpec>
    suspend fun download(access: DocumentAccess, expected: DocumentSummary, authorized: () -> Boolean): ApiResult<CachedDocument>
}
