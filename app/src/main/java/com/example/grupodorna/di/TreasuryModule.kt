package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteTreasuryRepository
import com.example.grupodorna.domain.repository.TreasuryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class TreasuryModule {
    @Binds @Singleton abstract fun bindTreasuryRepository(repository: RemoteTreasuryRepository): TreasuryRepository
}
