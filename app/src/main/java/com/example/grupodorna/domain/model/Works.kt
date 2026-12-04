package com.example.grupodorna.domain.model

import java.math.BigDecimal

typealias WorkCustomer = DirectoryEntry
data class WorkListItem(val id: Long, val code: String, val title: String, val state: String, val clientId: Long, val responsibleName: String? = null)
data class WorkDetail(val id: Long, val code: String, val title: String, val state: String,
    val customer: WorkCustomer, val address: ClientAddress? = null, val description: String? = null,
    val originalBudget: BigDecimal? = null, val startDate: String? = null,
    val plannedEndDate: String? = null, val actualEndDate: String? = null,
    val responsableContactoRelacionId: Long? = null, val responsableContactoId: Long? = null, val responsableNombre: String? = null, val responsableRol: String? = null)
data class WorkContactEntry(val id: Long, val contact: ClientContact, val role: String)
enum class WorkRelation { QUOTES, DOCUMENTS, OBSERVATIONS }
interface WorkRelatedItem { val id: Long; val workId: Long? }
data class WorkQuote(override val id: Long, override val workId: Long?, val number: String,
    val date: String, val state: String, val customerId: Long, val total: BigDecimal) : WorkRelatedItem
data class WorkDocument(override val id: Long, override val workId: Long?, val name: String,
    val type: String?, val uploadedAt: String) : WorkRelatedItem
data class WorkObservation(override val id: Long, override val workId: Long?, val authorId: Long,
    val createdAt: String, val state: String, val resolvedBy: Long? = null, val resolvedAt: String? = null) : WorkRelatedItem
data class WorksQuery(val companyId: Long, val page: Int = 0, val query: String = "",
    val byCode: Boolean = false, val state: String = "", val clientId: Long? = null)

data class WorkObservationDetail(val summary: WorkObservation, val text: String, val resolution: String?)
