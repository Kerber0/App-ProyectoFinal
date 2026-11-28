package com.example.grupodorna.domain.repository

import com.example.grupodorna.domain.model.DashboardQuery
import com.example.grupodorna.domain.model.DashboardResult

interface DashboardRepository {
    suspend fun load(query: DashboardQuery): DashboardResult
}
