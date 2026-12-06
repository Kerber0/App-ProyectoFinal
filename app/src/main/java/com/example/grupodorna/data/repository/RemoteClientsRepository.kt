package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.ClientsRepository
import javax.inject.Inject

class RemoteClientsRepository @Inject constructor(private val api: ApiService) : ClientsRepository {
    private fun validId(id: Long) = id in 1..Int.MAX_VALUE.toLong()
    private fun invalid() = ClientsResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    override suspend fun list(query: ClientsQuery): ClientsResult<ClientPage<ClientListItem>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100) return invalid()
        return page(api.execute(ClientsApi::class.java) {
            list(query.companyId, query.page, 20, query.order.wire, query.query.takeIf { it.isNotEmpty() })
        }, query.page, query.order.wire, { it.id }) { ClientListItem(it.id, it.nombre, it.codigo) }
    }
    override suspend fun detail(company: Long, client: Long): ClientsResult<ClientDetail> {
        if (!validId(company) || !validId(client)) return invalid()
        return when (val result = api.execute(ClientsApi::class.java) { detail(company, client) }) {
            is ApiResult.Failure -> ClientsResult.Failure(result.error)
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (it.id != client) invalid() else ClientsResult.Data(ClientDetail(it.id, it.codigo, it.nombre,
                    it.tipoEntidad, it.nifCif, it.telefono, it.movil, it.email, it.activo,
                    it.observaciones, it.ibanEnmascarado))
            }
        }
    }
    override suspend fun contacts(company: Long, client: Long, page: Int): ClientsResult<ClientPage<ClientContact>> {
        if (!validId(company) || !validId(client) || page !in 0..100000) return invalid()
        return page(api.execute(ClientsApi::class.java) { contacts(company, client, page, 20, "id,asc") },
            page, "id,asc", { it.id }) { ClientContact(it.id, it.nombre, it.apellidos, it.cargo,
                it.telefono, it.movil, it.email, it.principal, it.departamento, it.observaciones) }
    }
    override suspend fun addresses(company: Long, client: Long, page: Int): ClientsResult<ClientPage<ClientAddress>> {
        if (!validId(company) || !validId(client) || page !in 0..100000) return invalid()
        return page(api.execute(ClientsApi::class.java) { addresses(company, client, page, 20, "id,asc") },
            page, "id,asc", { it.id }) { ClientAddress(it.id, it.direccion, it.codigoPostal,
                it.poblacion, it.provincia, it.pais, it.principal, it.tipoDireccion, it.telefono, it.observaciones) }
    }
    private fun <T, R> page(result: ApiResult<ClientsPageDto<T>>, requested: Int, sort: String,
        id: (T) -> Long, map: (T) -> R): ClientsResult<ClientPage<R>> = when (result) {
        is ApiResult.Failure -> ClientsResult.Failure(result.error)
        ApiResult.NoContent -> invalid()
        is ApiResult.Success -> result.data.let { dto ->
            if (!dto.isValidDirectoryPage(requested, sort, id)) invalid()
            else ClientsResult.Data(ClientPage(dto.items.map(map), requested,
                requested < 100000 && requested.toLong() + 1 < dto.totalPages))
        }
    }
}
