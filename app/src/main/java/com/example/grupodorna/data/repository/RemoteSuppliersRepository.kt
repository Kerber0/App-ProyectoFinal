package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.*
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.SuppliersRepository
import javax.inject.Inject

class RemoteSuppliersRepository @Inject constructor(private val api: ApiService) : SuppliersRepository {
    private fun validId(id: Long) = id in 1..Int.MAX_VALUE.toLong()
    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
    private fun SupplierDto.valid() = validId(id) && tipo in setOf("EMPRESA", "AUTONOMO")
    private fun SupplierDto.domain() = Supplier(id, codigo, nombre, tipo, activo)
    private fun SupplierDetailDto.valid() = validId(id) && tipo in setOf("EMPRESA", "AUTONOMO")
    override suspend fun list(query: SuppliersQuery): ApiResult<DirectoryPage<Supplier>> {
        if (!validId(query.companyId) || query.page !in 0..100000 || query.query.length > 100) return invalid()
        val sort = if (query.byCode) "codigo,asc" else "nombre,asc"
        return when (val result = api.execute(SuppliersApi::class.java) {
            list(query.companyId, query.page, 20, sort, query.query.takeIf { it.isNotEmpty() })
        }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let { dto ->
                if (!dto.isValidDirectoryPage(query.page, sort) { it.id } || dto.items.any { !it.valid() }) invalid()
                else ApiResult.Success(DirectoryPage(dto.items.map { it.domain() }, dto.page,
                    dto.page < 100000 && dto.page.toLong() + 1 < dto.totalPages))
            }
        }
    }
    override suspend fun detail(company: Long, supplier: Long): ApiResult<SupplierDetail> {
        if (!validId(company) || !validId(supplier)) return invalid()
        return when (val result = api.execute(SuppliersApi::class.java) { detail(company, supplier) }) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let {
                if (!it.valid() || it.id != supplier) invalid() else ApiResult.Success(SupplierDetail(it.id, it.codigo,
                    it.nombre, it.tipo, it.activo, it.nifCif, it.telefono, it.movil, it.email,
                    it.observaciones, it.ibanEnmascarado))
            }
        }
    }
    override suspend fun contacts(company: Long, supplier: Long, page: Int): ApiResult<DirectoryPage<SupplierContact>> {
        if (!validId(company) || !validId(supplier) || page !in 0..100000) return invalid()
        val result=api.execute(SuppliersApi::class.java) { contacts(company,supplier,page,20,"id,asc") }
        return when (result) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> {
                val dto = result.data
                if (!dto.isValidDirectoryPage(page,"id,asc") { it.id }) invalid()
                else ApiResult.Success(DirectoryPage(dto.items.map { c -> ClientContact(c.id,c.nombre,c.apellidos,c.cargo,
                    c.telefono,c.movil,c.email,c.principal,c.departamento,c.observaciones) },page,page.toLong()+1<dto.totalPages))
            }
        }
    }
    override suspend fun addresses(company: Long, supplier: Long, page: Int): ApiResult<DirectoryPage<SupplierAddress>> {
        if (!validId(company) || !validId(supplier) || page !in 0..100000) return invalid()
        val result=api.execute(SuppliersApi::class.java) { addresses(company,supplier,page,20,"id,asc") }
        return when(result) {
            is ApiResult.Failure -> result
            ApiResult.NoContent -> invalid()
            is ApiResult.Success -> result.data.let { dto ->
                if(!dto.isValidDirectoryPage(page,"id,asc") { it.id }) invalid()
                else ApiResult.Success(DirectoryPage(dto.items.map { a -> ClientAddress(a.id,a.direccion,a.codigoPostal,
                    a.poblacion,a.provincia,a.pais,a.principal,a.tipoDireccion,a.telefono,a.observaciones) },page,
                    page.toLong()+1<dto.totalPages))
            }
        }
    }
}
