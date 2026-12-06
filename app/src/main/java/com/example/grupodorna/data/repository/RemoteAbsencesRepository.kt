package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.AbsencesRepository
import javax.inject.Inject

class RemoteAbsencesRepository @Inject constructor(private val api: ApiService) : AbsencesRepository {
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    override suspend fun own(query: OwnAbsenceQuery): ApiResult<OwnAbsencePage> {
        val selection = AbsenceSelection(AbsenceScope.SELF, null, query.from, query.until)
        if (query.companyId !in 1..Int.MAX_VALUE.toLong() || query.page !in 0..100000 ||
            !validAbsenceSelection(selection)) return invalid()
        val employeeId = when (val binding = api.execute(AbsencesApi::class.java) { ownEmployee(query.companyId) }) {
            is ApiResult.Failure -> return binding
            ApiResult.NoContent -> return invalid()
            is ApiResult.Success -> binding.data.id.takeIf { it in 1..Int.MAX_VALUE.toLong() } ?: return invalid()
        }
        return when (val response = api.execute(AbsencesApi::class.java) { own(query.companyId, query.page, 20, query.from, query.until) }) {
            is ApiResult.Failure -> response
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> {
                val page = response.data
                if (!page.isValidDirectoryPage(query.page, "id,asc", { it.id })) return invalid()
                val rows = page.items.map { dto ->
                    val type = AbsenceType.entries.find { it.name == dto.tipo } ?: return invalid()
                    AbsenceSummary(dto.id, dto.operarioId, dto.desde, dto.hasta, type, dto.cancelada)
                }
                if (rows.any { !it.matches(employeeId, selection) } || rows.zipWithNext().any { (a, b) -> a.id >= b.id }) invalid()
                else ApiResult.Success(OwnAbsencePage(employeeId, DirectoryPage(rows, page.page,
                    page.page < 100000 && page.page.toLong() + 1 < page.totalPages)))
            }
        }
    }
}
