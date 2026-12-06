package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteAbsencesRepository
import com.example.grupodorna.domain.repository.AbsencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class AbsencesModule {
    @Binds @Singleton abstract fun bindAbsencesRepository(repository: RemoteAbsencesRepository): AbsencesRepository
}
