package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteAuthRepository
import com.example.grupodorna.domain.repository.AuthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(implementation: RemoteAuthRepository): AuthRepository
}
