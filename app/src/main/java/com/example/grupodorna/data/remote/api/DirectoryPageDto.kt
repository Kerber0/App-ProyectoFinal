package com.example.grupodorna.data.remote.api

import kotlinx.serialization.Serializable

// Common pagination shape documented for client and supplier directories.
@Serializable data class DirectoryPageDto<T>(val items: List<T>, val page: Int, val size: Int,
    val totalElements: Long, val totalPages: Long, val sort: String)
