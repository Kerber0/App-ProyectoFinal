package com.example.grupodorna.domain.model

data class Supplier(val id: Long, val code: String, val name: String?, val type: String, val active: Boolean)
data class SupplierDetail(val id: Long, val code: String, val name: String?, val type: String,
    val active: Boolean, val taxId: String? = null, val phone: String? = null, val mobile: String? = null,
    val email: String? = null, val notes: String? = null, val maskedIban: String? = null)
typealias SupplierContact = ClientContact
typealias SupplierAddress = ClientAddress
data class SuppliersQuery(val companyId: Long, val page: Int = 0, val query: String = "", val byCode: Boolean = false)
data class DirectoryPage<T>(val items: List<T>, val page: Int, val hasNext: Boolean)
