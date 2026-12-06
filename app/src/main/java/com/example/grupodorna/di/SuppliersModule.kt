package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteSuppliersRepository
import com.example.grupodorna.domain.repository.SuppliersRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class SuppliersModule {
    @Binds @Singleton abstract fun bindSuppliersRepository(repository: RemoteSuppliersRepository): SuppliersRepository
}
