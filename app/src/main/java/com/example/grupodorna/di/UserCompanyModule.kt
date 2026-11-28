package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteUserCompanyRepository
import com.example.grupodorna.domain.repository.UserCompanyRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class UserCompanyModule {
    @Binds @Singleton
    abstract fun bindUserCompanyRepository(implementation: RemoteUserCompanyRepository): UserCompanyRepository
}
