package com.example.grupodorna.domain.model

import com.example.grupodorna.core.error.NetworkError

enum class ClientsOrder(val wire: String) { NAME_ASC("nombre,asc"), CODE_ASC("codigo,asc") }
data class ClientListItem(val id: Long, val name: String?, val code: String?)
data class ClientDetail(val id: Long, val code: String, val name: String?, val entityType: String,
    val taxId: String?, val phone: String?, val mobile: String?, val email: String?, val active: Boolean,
    val notes: String? = null, val maskedIban: String? = null)
data class ClientContact(val id: Long, val name: String, val surname: String? = null,
    val position: String? = null, val phone: String? = null, val mobile: String? = null,
    val email: String? = null, val primary: Boolean = false, val department: String? = null,
    val notes: String? = null)
data class ClientAddress(val id: Long, val street: String, val postalCode: String? = null,
    val town: String? = null, val province: String? = null, val country: String, val primary: Boolean = false,
    val type: String? = null, val phone: String? = null, val notes: String? = null)
data class ClientsQuery(val companyId: Long, val page: Int = 0, val query: String = "",
    val order: ClientsOrder = ClientsOrder.NAME_ASC)
typealias ClientPage<T> = DirectoryPage<T>
sealed interface ClientsResult<out T> {
    data class Data<T>(val value: T, val offline: ClientsOfflineCopy? = null) : ClientsResult<T>
    data class Failure(val error: NetworkError) : ClientsResult<Nothing>
}

/** Provenance of a bounded prior response, never a new online authorization. */
data class ClientsOfflineCopy(val savedAtUtcMillis: Long, val expiresElapsedMillis: Long, val epoch: String)
