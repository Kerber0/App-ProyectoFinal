package com.example.grupodorna.domain.model

enum class AbsenceScope { SELF, EMPLOYEE }
enum class AbsenceType { VACACIONES, PERMISO, BAJA, FALTA, OTRA }
fun CompanySession.canRequestOwnAbsences() = canRead("EMPRESA") && canRead("TRABAJO_PROPIO")
data class OwnAbsenceQuery(val companyId: Long, val from: String, val until: String, val page: Int = 0)
data class OwnAbsencePage(val employeeId: Long, val records: DirectoryPage<AbsenceSummary>)
/** Common minimum fields only; justification, notes and files do not belong to the list. */
data class AbsenceSummary(val id: Long, val employeeId: Long, val from: String, val until: String,
    val type: AbsenceType, val cancelled: Boolean)
data class AbsenceSelection(val scope: AbsenceScope, val employeeId: Long?, val from: String, val until: String)
/** Detail is a projection of an authorized list record, never an invented detail endpoint. */
data class AbsenceDetail(val summary: AbsenceSummary, val justified: Boolean? = null)
fun AbsenceDetail.matches(absenceId: Long, employeeId: Long, selection: AbsenceSelection) =
    summary.id == absenceId && summary.matches(employeeId, selection) &&
        (selection.scope != AbsenceScope.SELF || justified == null)
fun validAbsenceSelection(selection: AbsenceSelection) = validEmployeeAssignmentPeriod(selection.from, selection.until) &&
    when (selection.scope) {
        AbsenceScope.SELF -> selection.employeeId == null
        AbsenceScope.EMPLOYEE -> selection.employeeId?.let { it in 1..Int.MAX_VALUE.toLong() } == true
    }
fun AbsenceSummary.matches(employee: Long, selection: AbsenceSelection) = validAbsenceSelection(selection) &&
    (selection.scope == AbsenceScope.SELF || selection.employeeId == employee) &&
    employeeId == employee && id in 1..Int.MAX_VALUE.toLong() && employeeId in 1..Int.MAX_VALUE.toLong() &&
    validEmployeeDate(from) && validEmployeeDate(until) && until >= from &&
    from <= selection.until && until >= selection.from
