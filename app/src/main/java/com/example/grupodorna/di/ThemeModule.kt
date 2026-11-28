package com.example.grupodorna.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.grupodorna.data.local.DataStoreThemePreferenceRepository
import com.example.grupodorna.domain.repository.ThemePreferenceRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ThemePreferences

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ThemeModule {
    @Binds
    @Singleton
    abstract fun bindThemePreferences(
        implementation: DataStoreThemePreferenceRepository
    ): ThemePreferenceRepository

    companion object {
        @Provides
        @Singleton
        @ThemePreferences
        fun provideThemePreferences(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create {
                context.preferencesDataStoreFile("appearance.preferences_pb")
            }
    }
}
