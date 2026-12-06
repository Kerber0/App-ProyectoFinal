package com.example.grupodorna.domain.model

/** Minimum directory fields from Operario; employment dates/category belong to the detail. */
data class EmployeeSummary(val id: Long, val code: String, val name: String?)
data class EmployeeDetail(val summary: EmployeeSummary, val category: String?, val startDate: String, val endDate: String?)
data class EmployeeAssignment(val id: Long, val employeeId: Long, val workId: Long,
    val from: String, val until: String?, val cancelled: Boolean)
data class EmployeeQuery(val companyId: Long, val page: Int = 0, val query: String = "", val sort: String = "id,asc")
fun CompanySession.canReadEmployees() = canRead("EMPRESA") && canRead("OPERARIOS")
fun CompanySession.canReadEmployeeAssignments() = canReadEmployees() && canRead("OBRAS")
