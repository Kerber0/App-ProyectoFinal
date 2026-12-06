package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteVehiclesRepository
import com.example.grupodorna.domain.repository.VehiclesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VehiclesModule {
    @Binds
    @Singleton
    abstract fun bindVehiclesRepository(repository: RemoteVehiclesRepository): VehiclesRepository
}
