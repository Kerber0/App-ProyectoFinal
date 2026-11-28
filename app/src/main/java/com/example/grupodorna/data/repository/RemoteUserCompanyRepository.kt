package com.example.grupodorna.data.repository

import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.data.remote.api.ApiService
import com.example.grupodorna.data.remote.api.AuthApi
import com.example.grupodorna.data.remote.api.CompanyApi
import com.example.grupodorna.domain.model.*
import com.example.grupodorna.domain.repository.UserCompanyRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteUserCompanyRepository @Inject constructor(private val api: ApiService) : UserCompanyRepository {
    override suspend fun directory(): ApiResult<SessionDirectory> {
        val profile = api.execute(AuthApi::class.java) { me() }
        if (profile is ApiResult.Failure) return profile
        if (profile !is ApiResult.Success || profile.data.id <= 0 || profile.data.usuario.isBlank()) return invalid()
        val roles = api.execute(AuthApi::class.java) { roles() }
        if (roles is ApiResult.Failure) return roles
        if (roles !is ApiResult.Success || roles.data.any {
                it.rol <= 0 || it.nombre.isBlank() || it.global != (it.empresa == null) ||
                    (it.empresa != null && it.empresa <= 0)
            } || roles.data.map { it.rol to it.empresa }.distinct().size != roles.data.size) return invalid()
        val companies = api.execute(CompanyApi::class.java) { companies() }
        if (companies is ApiResult.Failure) return companies
        if (companies !is ApiResult.Success || companies.data.any { it.id <= 0 || it.nombre.isBlank() } ||
            companies.data.map { it.id }.distinct().size != companies.data.size) return invalid()
        val companyById = companies.data.associate { it.id to Company(it.id, it.nombre) }
        if (roles.data.any { it.empresa != null && it.empresa !in companyById }) return invalid()
        return ApiResult.Success(SessionDirectory(SessionUser(profile.data.id, profile.data.usuario),
            companies.data.map { companyById.getValue(it.id) }, roles.data.map {
                OwnRole(it.rol, it.nombre, it.empresa?.let(companyById::getValue))
            }))
    }

    override suspend fun permissions(companyId: Long): ApiResult<List<CompanyPermission>> {
        if (companyId <= 0) return invalid()
        val result = api.execute(CompanyApi::class.java) { permissions(companyId) }
        if (result is ApiResult.Failure) return result
        if (result !is ApiResult.Success || result.data.any { dto ->
                dto.permiso.isBlank() || PermissionLevel.entries.none { it.name == dto.nivel }
            } || result.data.map { it.permiso }.distinct().size != result.data.size) return invalid()
        return ApiResult.Success(result.data.map { CompanyPermission(it.permiso, PermissionLevel.valueOf(it.nivel)) })
    }

    private fun invalid() = ApiResult.Failure(NetworkError(NetworkError.Kind.INVALID_RESPONSE))
}
