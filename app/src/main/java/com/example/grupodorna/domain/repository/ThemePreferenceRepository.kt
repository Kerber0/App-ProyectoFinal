package com.example.grupodorna.domain.repository

import com.example.grupodorna.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface ThemePreferenceRepository {
    val mode: Flow<ThemeMode>

    suspend fun setMode(mode: ThemeMode)
}
