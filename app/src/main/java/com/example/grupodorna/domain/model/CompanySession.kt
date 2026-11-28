package com.example.grupodorna.domain.model

data class SessionUser(val id: Long, val username: String) {
    override fun toString() = "SessionUser([REDACTED])"
}

data class Company(val id: Long, val name: String)

enum class PermissionLevel { LECTURA, ESCRITURA, ADMIN }

data class CompanyPermission(val name: String, val level: PermissionLevel)

// Informational assignments only. Effective permissions always come from the permissions endpoint.
data class OwnRole(val id: Long, val name: String, val company: Company?)

data class SessionDirectory(val user: SessionUser, val companies: List<Company>, val roles: List<OwnRole> = emptyList())

data class CompanySession(val user: SessionUser, val company: Company, val permissions: List<CompanyPermission>,
    val permissionsConfirmedElapsedMillis: Long? = null) {
    fun canRead(permission: String) = permissions.any { it.name == permission }
    fun canWrite(permission: String) = permissions.any {
        it.name == permission && it.level in setOf(PermissionLevel.ESCRITURA, PermissionLevel.ADMIN)
    }
}
