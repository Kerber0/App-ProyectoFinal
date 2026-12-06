package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.VehiclesPage
import com.example.grupodorna.domain.model.VehiclesQuery

interface VehiclesRepository {
    suspend fun load(query: VehiclesQuery): ApiResult<VehiclesPage>
}
