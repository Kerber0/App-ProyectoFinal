package com.example.grupodorna.domain.repository

import com.example.grupodorna.domain.model.*

interface DocumentFiles {
    fun clear()
    fun open(document: CachedDocument, current: DocumentAccess?, authorized: Boolean = false): DocumentOpenResult
    fun share(document: CachedDocument, current: DocumentAccess?, authorized: Boolean = false): DocumentOpenResult
}
