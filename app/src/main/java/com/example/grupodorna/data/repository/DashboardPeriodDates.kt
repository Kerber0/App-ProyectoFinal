package com.example.grupodorna.data.repository

import com.example.grupodorna.domain.model.DashboardDateRange
import com.example.grupodorna.domain.model.DashboardPeriod
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import javax.inject.Inject

class DashboardPeriodDates @Inject constructor() {
    // UI periods mean complete natural months/year in the device calendar. HTTP sends dates, not timestamps.
    fun resolve(period: DashboardPeriod, now: Calendar = Calendar.getInstance()): DashboardDateRange {
        val start = GregorianCalendar(now.timeZone, Locale.ROOT).apply {
            timeInMillis = now.timeInMillis
            set(Calendar.DAY_OF_MONTH, 1)
            when (period) {
                DashboardPeriod.PREVIOUS_MONTH -> add(Calendar.MONTH, -1)
                DashboardPeriod.CURRENT_YEAR -> set(Calendar.MONTH, Calendar.JANUARY)
                else -> Unit
            }
        }
        require(start.get(Calendar.YEAR) in 1000..9999)
        val end = (start.clone() as Calendar).apply {
            if (period == DashboardPeriod.CURRENT_YEAR) set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = start.timeZone }
        return DashboardDateRange(format.format(start.time), format.format(end.time))
    }
}
