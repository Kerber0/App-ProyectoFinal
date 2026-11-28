package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteDashboardRepository
import com.example.grupodorna.domain.repository.DashboardRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DashboardModule {
    @Binds @Singleton
    abstract fun bindDashboardRepository(implementation: RemoteDashboardRepository): DashboardRepository
}
