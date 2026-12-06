package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.ApiService
import com.example.grupodorna.data.remote.api.DirectoryPageDto
import com.example.grupodorna.data.remote.api.VehicleDto
import com.example.grupodorna.data.remote.api.VehiclesApi
import com.example.grupodorna.domain.model.Company
import com.example.grupodorna.domain.model.FleetCoverage
import com.example.grupodorna.domain.model.VehicleSummary
import com.example.grupodorna.domain.model.VehiclesPage
import com.example.grupodorna.domain.model.VehiclesQuery
import com.example.grupodorna.domain.model.VehiclesScope
import com.example.grupodorna.domain.repository.VehiclesRepository
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

class RemoteVehiclesRepository @Inject constructor(
    private val api: ApiService
) : VehiclesRepository {
    private val companySorts = setOf(
        "id,asc", "id,desc",
        "matricula,asc", "matricula,desc",
        "marca,asc", "marca,desc",
        "modelo,asc", "modelo,desc",
        "fechaItv,asc", "fechaItv,desc",
        "kilometros,asc", "kilometros,desc"
    )
    private val groupSorts = companySorts + setOf("empresa,asc", "empresa,desc")

    private fun validId(value: Long) = value in 1..Int.MAX_VALUE.toLong()
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))

    private fun validDate(value: String?): Boolean {
        if (value == null) return true
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value)) return false
        val pos = ParsePosition(0)
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
                gregorianChange = Date(Long.MIN_VALUE)
                isLenient = false
            }
        }
        return format.parse(value, pos) != null && pos.index == value.length
    }

    private fun VehicleDto.valid(expectedCompanyId: Long? = null): Boolean =
        validId(id) &&
            matricula.isNotBlank() &&
            marca.isNotBlank() &&
            modelo.isNotBlank() &&
            kilometros >= 0 &&
            validId(empresaId) &&
            !empresaNombre.isNullOrBlank() &&
            (expectedCompanyId == null || empresaId == expectedCompanyId) &&
            validDate(fechaMatriculacion) &&
            validDate(fechaItv) &&
            validDate(fechaSeguro)

    private fun VehicleDto.toDomain() = VehicleSummary(
        id = id,
        matricula = matricula,
        marca = marca,
        modelo = modelo,
        version = version,
        combustible = combustible,
        color = color,
        fechaMatriculacion = fechaMatriculacion,
        kilometros = kilometros,
        fechaItv = fechaItv,
        fechaSeguro = fechaSeguro,
        numeroPoliza = numeroPoliza,
        companiaSeguro = companiaSeguro,
        observaciones = observaciones,
        activo = activo,
        empresaId = empresaId,
        empresaNombre = empresaNombre!!
    )

    override suspend fun load(query: VehiclesQuery): ApiResult<VehiclesPage> {
        if (query.page !in 0..100000 || query.query.length > 100) return invalid()
        return when (query.scope) {
            VehiclesScope.COMPANY -> loadCompany(query)
            VehiclesScope.GROUP -> loadGroup(query)
        }
    }

    private suspend fun loadCompany(query: VehiclesQuery): ApiResult<VehiclesPage> {
        if (!validId(query.companyId) || query.filterCompanyId != null || query.sort !in companySorts) {
            return invalid()
        }
        val result = api.execute(VehiclesApi::class.java) {
            companyFleet(
                company = query.companyId,
                page = query.page,
                size = PAGE_SIZE,
                sort = query.sort,
                query = query.query.takeIf(String::isNotEmpty)
            )
        }
        return when (result) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> {
                val dto = result.data
                if (!dto.isValidDirectoryPage(query.page, query.sort) { it.id } ||
                    dto.items.any { !it.valid(expectedCompanyId = query.companyId) }
                ) {
                    invalid()
                } else {
                    ApiResult.Success(
                        VehiclesPage(
                            items = dto.items.map { it.toDomain() },
                            page = dto.page,
                            size = dto.size,
                            totalElements = dto.totalElements,
                            totalPages = dto.totalPages,
                            hasNext = dto.page < 100000 && dto.page.toLong() + 1 < dto.totalPages,
                            sort = dto.sort,
                            coverage = null
                        )
                    )
                }
            }
        }
    }

    private suspend fun loadGroup(query: VehiclesQuery): ApiResult<VehiclesPage> {
        if (query.sort !in groupSorts || query.filterCompanyId?.let { !validId(it) } == true) {
            return invalid()
        }
        val result = api.execute(VehiclesApi::class.java) {
            groupFleet(
                page = query.page,
                size = PAGE_SIZE,
                sort = query.sort,
                query = query.query.takeIf(String::isNotEmpty),
                companyFilter = query.filterCompanyId
            )
        }
        return when (result) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> {
                val dto = result.data
                val pageEnvelope = DirectoryPageDto(
                    items = dto.items,
                    page = dto.page,
                    size = dto.size,
                    totalElements = dto.totalElements,
                    totalPages = dto.totalPages,
                    sort = dto.sort
                )
                val validScope = dto.ambito in setOf("GRUPO_COMPLETO", "EMPRESAS_AUTORIZADAS") &&
                    dto.grupoCompleto == (dto.ambito == "GRUPO_COMPLETO") &&
                    dto.empresasAutorizadas.isNotEmpty() &&
                    dto.empresasAutorizadas.all { validId(it.id) && it.nombre.isNotBlank() } &&
                    dto.empresasAutorizadas.map { it.id }.distinct().size == dto.empresasAutorizadas.size &&
                    dto.totalEmpresasGrupo >= dto.empresasAutorizadas.size &&
                    (!dto.grupoCompleto || (dto.totalEmpresasGrupo > 0 && dto.empresasAutorizadas.size == dto.totalEmpresasGrupo))
                val authorizedIds = dto.empresasAutorizadas.map { it.id }.toSet()
                val filterValid = query.filterCompanyId == null || query.filterCompanyId in authorizedIds
                if (!validScope || !filterValid ||
                    !pageEnvelope.isValidDirectoryPage(query.page, query.sort) { it.id } ||
                    dto.items.any { !it.valid(query.filterCompanyId) || it.empresaId !in authorizedIds }
                ) {
                    invalid()
                } else {
                    ApiResult.Success(
                        VehiclesPage(
                            items = dto.items.map { it.toDomain() },
                            page = dto.page,
                            size = dto.size,
                            totalElements = dto.totalElements,
                            totalPages = dto.totalPages,
                            hasNext = dto.page < 100000 && dto.page.toLong() + 1 < dto.totalPages,
                            sort = dto.sort,
                            coverage = FleetCoverage(
                                scopeCode = dto.ambito,
                                fullGroup = dto.grupoCompleto,
                                authorizedCompanies = dto.empresasAutorizadas.map { Company(it.id, it.nombre) },
                                totalGroupCompanies = dto.totalEmpresasGrupo
                            )
                        )
                    )
                }
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
