package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteReportsRepository
import com.example.grupodorna.domain.repository.ReportsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class ReportsModule {
    @Binds @Singleton abstract fun repository(remote: RemoteReportsRepository): ReportsRepository
}
