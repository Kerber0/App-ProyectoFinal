package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.WorksRepository
import java.text.SimpleDateFormat
import java.text.ParsePosition
import java.util.Locale
import java.util.TimeZone
import java.util.GregorianCalendar
import java.util.Date
import javax.inject.Inject

class RemoteWorksRepository @Inject constructor(private val api: ApiService) : WorksRepository {
    private fun validId(id: Long) = id in 1..Int.MAX_VALUE.toLong()
    private fun scope(company: Long, work: Long, page: Int = 0) = validId(company) && validId(work) && page in 0..100000
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private fun validDate(value: String?): Boolean = value == null ||
        (Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value) && validLocal(value, "yyyy-MM-dd"))
    private fun validLocal(value: String, pattern: String): Boolean {
        val position = ParsePosition(0)
        val format = SimpleDateFormat(pattern, Locale.ROOT).apply {
            calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
                gregorianChange = Date(Long.MIN_VALUE); isLenient = false
            }
        }
        return format.parse(value, position) != null && position.index == value.length
    }
    private fun validInstant(value: String) = Regex(
        "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]+)?(Z|[+-][0-9]{2}:[0-9]{2})").matches(value) &&
        validLocal(value.take(19), "yyyy-MM-dd'T'HH:mm:ss") &&
        (value.endsWith("Z") || (value.takeLast(5).take(2).toInt() <= 23 && value.takeLast(2).toInt() <= 59))

    override suspend fun list(query: WorksQuery): ApiResult<DirectoryPage<WorkListItem>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100 ||
            query.state.length > 300 || query.clientId?.let { !validId(it) } == true) return invalid()
        val sort = if (query.byCode) "codigo,asc" else "titulo,asc"
        return page(api.execute(WorksApi::class.java) { list(query.companyId, query.page, 20, sort,
            query.query.takeIf(String::isNotEmpty), query.state.takeIf(String::isNotEmpty), query.clientId) },
            query.page, sort, { it.id }, { validId(it.clienteId) }) { WorkListItem(it.id, it.codigo, it.titulo, it.estado, it.clienteId, it.responsableNombre) }
    }
    override suspend fun detail(company: Long, work: Long): ApiResult<WorkDetail> {
        if (!scope(company, work)) return invalid()
        return when (val result = api.execute(WorksApi::class.java) { detail(company, work) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let { dto ->
                if (dto.id != work || !validId(dto.cliente.id) || dto.direccion?.let { !validId(it.id) } == true ||
                    dto.presupuesto.signum() < 0 || !validDate(dto.fechaInicio) || !validDate(dto.fechaFinPrevista) || !validDate(dto.fechaFinReal) ||
                    dto.responsableContactoRelacionId?.let { !validId(it) } == true ||
                    dto.responsableContactoId?.let { !validId(it) } == true) invalid()
                else ApiResult.Success(WorkDetail(dto.id, dto.codigo, dto.titulo, dto.estado,
                    WorkCustomer(dto.cliente.id, dto.cliente.nombre, dto.cliente.codigo), dto.direccion?.let {
                        ClientAddress(it.id, it.direccion, it.codigoPostal, it.poblacion, it.provincia, it.pais, it.principal)
                    }, dto.descripcion, dto.presupuesto, dto.fechaInicio, dto.fechaFinPrevista, dto.fechaFinReal,
                    dto.responsableContactoRelacionId, dto.responsableContactoId, dto.responsableNombre, dto.responsableRol))
            }
        }
    }
    override suspend fun contacts(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkContactEntry>> {
        if (!scope(company, work, page)) return invalid()
        return page(api.execute(WorksApi::class.java) { contacts(company, work, page, 20, "id,asc") }, page,
            "id,asc", { it.id }, { validId(it.contacto.id) }) { it.toDomain() }
    }
    override suspend fun contact(company: Long, work: Long, relation: Long): ApiResult<WorkContactEntry> {
        if (!scope(company, work) || !validId(relation)) return invalid()
        return when (val result = api.execute(WorksApi::class.java) { contact(company, work, relation) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (it.id != relation || !validId(it.contacto.id)) invalid() else ApiResult.Success(it.toDomain())
            }
        }
    }
    private fun WorkContactDto.toDomain() = contacto.let {
        WorkContactEntry(id, ClientContact(it.id, it.nombre, it.apellidos, it.cargo,
            it.telefono, it.movil, it.email, it.principal, it.departamento, it.observaciones), rol)
    }
    override suspend fun quotes(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkQuote>> {
        if (!scope(company, work, page)) return invalid()
        return page(api.execute(WorksApi::class.java) { quotes(company, work, page, 20, "id,asc") }, page,
            "id,asc", { it.id }, { it.obraId == work && validId(it.clienteId) && validDate(it.fecha) }) {
            WorkQuote(it.id, it.obraId, it.numero, it.fecha, it.estado, it.clienteId, it.total)
        }
    }
    override suspend fun documents(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkDocument>> {
        if (!scope(company, work, page)) return invalid()
        return page(api.execute(WorksApi::class.java) { documents(company, work, page, 20, "id,asc") }, page,
            "id,asc", { it.id }, { it.obraId == work && Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}").matches(it.fechaSubida) &&
                validLocal(it.fechaSubida, "yyyy-MM-dd'T'HH:mm:ss") }) {
            WorkDocument(it.id, it.obraId, it.nombre, it.tipo, it.fechaSubida)
        }
    }
    override suspend fun observations(company: Long, work: Long, page: Int): ApiResult<DirectoryPage<WorkObservation>> {
        if (!scope(company, work, page)) return invalid()
        return page(api.execute(WorksApi::class.java) { observations(company, work, page, 20) }, page,
            "id,asc", { it.id }, { it.obraId == work && validId(it.autorId) && validInstant(it.fechaCreacion) &&
                it.estado in setOf("ABIERTA", "RESUELTA") && it.resueltoPor?.let { person -> validId(person) } != false &&
                it.fechaResolucion?.let(::validInstant) != false }) {
            WorkObservation(it.id, it.obraId, it.autorId, it.fechaCreacion, it.estado, it.resueltoPor, it.fechaResolucion)
        }
    }
    override suspend fun observation(company: Long, work: Long, id: Long): ApiResult<WorkObservationDetail> {
        if (!scope(company, work) || !validId(id)) return invalid()
        return observationResult(api.execute(WorksApi::class.java) { observation(company, work, id) }, work, id)
    }
    override val writesAvailable: Boolean get() = api.isConfigured
    override suspend fun createObservation(company: Long, work: Long, text: String): ApiResult<WorkObservationDetail> {
        if (!scope(company, work) || validateObservationText(text) != null) return invalid()
        return observationResult(api.execute(WorksApi::class.java) { createObservation(company, work, NewObservationDto(text)) }, work, null)
            .requireObservationState("ABIERTA")
    }
    override suspend fun resolveObservation(company: Long, work: Long, id: Long, text: String): ApiResult<WorkObservationDetail> {
        if (!scope(company, work) || !validId(id) || validateObservationText(text) != null) return invalid()
        return observationResult(api.execute(WorksApi::class.java) { resolveObservation(company, work, id, ResolveObservationDto(text)) }, work, id)
            .requireObservationState("RESUELTA")
    }
    private fun ApiResult<WorkObservationDetail>.requireObservationState(expected: String): ApiResult<WorkObservationDetail> =
        if (this is ApiResult.Success && (data.summary.state != expected ||
                (expected == "RESUELTA" && (data.resolution == null || data.summary.resolvedAt == null || data.summary.resolvedBy == null)) ||
                (expected == "ABIERTA" && (data.resolution != null || data.summary.resolvedAt != null || data.summary.resolvedBy != null)))) invalid() else this

    private fun observationResult(result: ApiResult<WorkObservationDetailDto>, work: Long, id: Long?): ApiResult<WorkObservationDetail> = when (result) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if ((id != null && it.id != id) || !validId(it.id) || it.obraId != work || !validId(it.autorId) || !validInstant(it.fechaCreacion) ||
                    it.estado !in setOf("ABIERTA", "RESUELTA") || it.resueltoPor?.let(::validId) == false ||
                    it.fechaResolucion?.let(::validInstant) == false || it.texto.codePointCount(0, it.texto.length) > 2000 ||
                    it.resolucion?.let { text -> text.codePointCount(0, text.length) > 2000 } == true) invalid()
                else ApiResult.Success(WorkObservationDetail(WorkObservation(it.id, it.obraId, it.autorId,
                    it.fechaCreacion, it.estado, it.resueltoPor, it.fechaResolucion), it.texto, it.resolucion))
            }
        }

    private fun <T, R> page(result: ApiResult<DirectoryPageDto<T>>, requested: Int, sort: String,
        id: (T) -> Long, valid: (T) -> Boolean, map: (T) -> R): ApiResult<DirectoryPage<R>> = when (result) {
        is ApiResult.Failure -> result
        ApiResult.NoContent -> invalid()
        is ApiResult.Success -> result.data.let { dto ->
            if (!dto.isValidDirectoryPage(requested, sort, id) || dto.items.any { !valid(it) }) invalid()
            else ApiResult.Success(DirectoryPage(dto.items.map(map), dto.page,
                dto.page < 100000 && dto.page.toLong() + 1 < dto.totalPages))
        }
    }
}
