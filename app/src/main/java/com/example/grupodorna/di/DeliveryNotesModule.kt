package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteDeliveryNotesRepository
import com.example.grupodorna.domain.repository.DeliveryNotesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class DeliveryNotesModule {
    @Binds @Singleton abstract fun bindDeliveryNotesRepository(repository: RemoteDeliveryNotesRepository): DeliveryNotesRepository
}
