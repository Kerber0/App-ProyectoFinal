package com.example.grupodorna.data.repository

import com.example.grupodorna.data.remote.api.DirectoryPageDto

internal fun <T> DirectoryPageDto<T>.isValidDirectoryPage(requested: Int, expectedSort: String, id: (T) -> Long): Boolean {
    if (totalElements < 0) return false
    val expectedPages = totalElements / 20 + if (totalElements % 20 > 0) 1 else 0
    val expectedCount = (totalElements - requested.toLong() * 20).coerceIn(0, 20).toInt()
    return page == requested && size == 20 && sort == expectedSort && totalPages == expectedPages &&
        items.size == expectedCount && items.all { id(it) in 1..Int.MAX_VALUE.toLong() } &&
        items.map(id).distinct().size == items.size
}
