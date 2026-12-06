package com.example.grupodorna.di

import com.example.grupodorna.data.repository.CachedClientsRepository
import com.example.grupodorna.domain.repository.ClientsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
internal abstract class ClientsModule {
    @Binds @Singleton abstract fun bindClientsRepository(repository: CachedClientsRepository): ClientsRepository
}
