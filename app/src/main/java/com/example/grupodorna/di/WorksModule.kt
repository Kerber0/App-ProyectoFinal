package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteWorksRepository
import com.example.grupodorna.domain.repository.WorksRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class WorksModule {
    @Binds @Singleton abstract fun bindWorksRepository(repository: RemoteWorksRepository): WorksRepository
}
