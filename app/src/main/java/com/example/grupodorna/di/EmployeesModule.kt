package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteEmployeesRepository
import com.example.grupodorna.domain.repository.EmployeesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class EmployeesModule {
    @Binds @Singleton abstract fun bindEmployeesRepository(repository: RemoteEmployeesRepository): EmployeesRepository
}
