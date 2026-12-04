package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteInvoicesRepository
import com.example.grupodorna.domain.repository.InvoicesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class InvoicesModule {
    @Binds @Singleton abstract fun bindInvoicesRepository(repository: RemoteInvoicesRepository): InvoicesRepository
}
