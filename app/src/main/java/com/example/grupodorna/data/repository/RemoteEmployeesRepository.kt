package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.EmployeesRepository
import javax.inject.Inject

class RemoteEmployeesRepository @Inject constructor(private val api: ApiService) : EmployeesRepository {
    private fun validId(value: Long) = value in 1..Int.MAX_VALUE.toLong()
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private fun EmployeeDto.valid() = validId(id) && validEmployeeDate(fechaAlta) && fechaBaja?.let(::validEmployeeDate) != false
    private fun EmployeeDto.summary() = EmployeeSummary(id, codigo, nombre)
    override suspend fun list(query: EmployeeQuery): ApiResult<DirectoryPage<EmployeeSummary>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100 ||
            query.sort !in setOf("id,asc", "id,desc", "codigo,asc", "codigo,desc", "nombre,asc", "nombre,desc")) return invalid()
        return page(api.execute(EmployeesApi::class.java) { list(query.companyId, query.page, 20, query.sort, query.query.takeIf(String::isNotEmpty)) },
            query.page, query.sort, { it.id }, { it.valid() }) { it.summary() }
    }
    override suspend fun detail(company: Long, id: Long): ApiResult<EmployeeDetail> {
        if (!validId(company) || !validId(id)) return invalid()
        return when (val result = api.execute(EmployeesApi::class.java) { detail(company, id) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (it.id != id || !it.valid()) invalid() else ApiResult.Success(EmployeeDetail(it.summary(), it.categoria, it.fechaAlta, it.fechaBaja))
            }
        }
    }
    override suspend fun assignments(company: Long, id: Long, from: String, until: String, page: Int): ApiResult<DirectoryPage<EmployeeAssignment>> {
        if (!validId(company) || !validId(id) || page !in 0..100000 || !validEmployeeAssignmentPeriod(from, until)) return invalid()
        return page(api.execute(EmployeesApi::class.java) { assignments(company, id, page, 20, from, until) }, page,
            "id,asc", { it.id }, { it.model().matches(id, from, until) }) { it.model() }
    }
    private fun EmployeeAssignmentDto.model() = EmployeeAssignment(id, operarioId, obraId, desde, hasta, cancelada)
    private fun <T, R> page(result: ApiResult<DirectoryPageDto<T>>, requested: Int, sort: String,
        rowId: (T) -> Long, valid: (T) -> Boolean, map: (T) -> R): ApiResult<DirectoryPage<R>> = when (result) {
        is ApiResult.Failure -> result
        ApiResult.NoContent -> invalid()
        is ApiResult.Success -> result.data.let {
            if (!it.isValidDirectoryPage(requested, sort, rowId) || it.items.any { row -> !valid(row) }) invalid()
            else ApiResult.Success(DirectoryPage(it.items.map(map), it.page, it.page < 100000 && it.page.toLong() + 1 < it.totalPages))
        }
    }
}
