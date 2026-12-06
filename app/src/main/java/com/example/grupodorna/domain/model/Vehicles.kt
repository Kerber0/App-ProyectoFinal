package com.example.grupodorna.domain.model

enum class VehiclesScope { COMPANY, GROUP }

enum class VehicleSort(val sortKey: String, val groupOnly: Boolean = false) {
    MATRICULA_ASC("matricula,asc"),
    MARCA_ASC("marca,asc"),
    MODELO_ASC("modelo,asc"),
    EMPRESA_ASC("empresa,asc", groupOnly = true),
    ID_ASC("id,asc")
}

data class VehicleSummary(
    val id: Long,
    val matricula: String,
    val marca: String,
    val modelo: String,
    val version: String?,
    val combustible: String?,
    val color: String?,
    val fechaMatriculacion: String?,
    val kilometros: Int,
    val fechaItv: String?,
    val fechaSeguro: String?,
    val numeroPoliza: String?,
    val companiaSeguro: String?,
    val observaciones: String?,
    val activo: Boolean,
    val empresaId: Long,
    val empresaNombre: String
)

data class FleetCoverage(
    val scopeCode: String,
    val fullGroup: Boolean,
    val authorizedCompanies: List<Company>,
    val totalGroupCompanies: Int
)

data class VehiclesPage(
    val items: List<VehicleSummary>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Long,
    val hasNext: Boolean,
    val sort: String,
    val coverage: FleetCoverage? = null
)

data class VehiclesQuery(
    val scope: VehiclesScope,
    val companyId: Long,
    val page: Int = 0,
    val sort: String = "id,asc",
    val query: String = "",
    val filterCompanyId: Long? = null
)

fun CompanySession.canReadVehicles() = canRead("EMPRESA") && canRead("VEHICULOS")
