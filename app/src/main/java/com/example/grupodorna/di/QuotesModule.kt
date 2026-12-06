package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteQuotesRepository
import com.example.grupodorna.domain.repository.QuotesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class QuotesModule {
    @Binds @Singleton abstract fun bindQuotesRepository(repository: RemoteQuotesRepository): QuotesRepository
}
