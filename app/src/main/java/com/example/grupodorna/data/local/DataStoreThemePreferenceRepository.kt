package com.example.grupodorna.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.grupodorna.di.ThemePreferences
import com.example.grupodorna.domain.model.ThemeMode
import com.example.grupodorna.domain.repository.ThemePreferenceRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
internal class DataStoreThemePreferenceRepository @Inject constructor(
    @param:ThemePreferences private val dataStore: DataStore<Preferences>
) : ThemePreferenceRepository {
    override val mode: Flow<ThemeMode> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            preferences[ThemeModeKey]?.let { stored ->
                ThemeMode.entries.firstOrNull { it.name == stored }
            } ?: ThemeMode.SYSTEM
        }
        .distinctUntilChanged()

    override suspend fun setMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            if (mode == ThemeMode.SYSTEM) preferences.remove(ThemeModeKey)
            else preferences[ThemeModeKey] = mode.name
        }
    }

    private companion object {
        val ThemeModeKey = stringPreferencesKey("theme_mode")
    }
}
