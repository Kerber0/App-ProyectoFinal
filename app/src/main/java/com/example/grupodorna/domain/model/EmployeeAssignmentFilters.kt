package com.example.grupodorna.domain.model

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*

private fun employeeDate(value: String): Date? {
    if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value) || value.take(4).toInt() !in 1..9999) return null
    val pos = ParsePosition(0)
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
            gregorianChange = Date(Long.MIN_VALUE); isLenient = false
        }
    }
    return parser.parse(value, pos)?.takeIf { pos.index == value.length }
}
fun validEmployeeDate(value: String) = employeeDate(value) != null
fun validEmployeeAssignmentPeriod(from: String, until: String): Boolean {
    val start = employeeDate(from) ?: return false
    val end = employeeDate(until) ?: return false
    return end.time - start.time in 0L..366L * 86_400_000L
}
fun EmployeeAssignment.matches(employee: Long, from: String, until: String): Boolean =
    employeeId == employee && id in 1..Int.MAX_VALUE.toLong() && workId in 1..Int.MAX_VALUE.toLong() &&
        validEmployeeDate(this.from) && (this.until == null || validEmployeeDate(this.until) && this.until >= this.from) &&
        validEmployeeAssignmentPeriod(from, until) && this.from <= until && (this.until == null || this.until >= from)
