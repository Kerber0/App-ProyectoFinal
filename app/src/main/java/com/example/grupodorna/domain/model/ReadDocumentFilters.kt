package com.example.grupodorna.domain.model

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.*

fun validDocumentId(value: String) = value.isEmpty() ||
    (value.all { it in '0'..'9' } && value.toLongOrNull()?.let { it in 1..Int.MAX_VALUE.toLong() } == true)
fun validDocumentDate(value: String): Boolean {
    if (value.isEmpty()) return true
    if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value) || value.take(4).toInt() !in 1000..9999) return false
    val pos = ParsePosition(0)
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
        calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
            gregorianChange = Date(Long.MIN_VALUE); isLenient = false
        }
    }
    return parser.parse(value, pos) != null && pos.index == value.length
}
fun validDocumentRange(from: String, until: String) = validDocumentDate(from) && validDocumentDate(until) &&
    (from.isEmpty() || until.isEmpty() || from <= until)

