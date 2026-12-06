package com.example.grupodorna.domain.repository

import com.example.grupodorna.core.network.ApiResult
import com.example.grupodorna.domain.model.*

interface AbsencesRepository {
    /** Revalidate the server-owned binding before each page. No selectable employee identity. */
    suspend fun own(query: OwnAbsenceQuery): ApiResult<OwnAbsencePage>
}
