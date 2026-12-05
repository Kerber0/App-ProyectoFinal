package com.example.grupodorna.di

import com.example.grupodorna.data.repository.RemoteOrdersRepository
import com.example.grupodorna.domain.repository.OrdersRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
abstract class OrdersModule {
    @Binds @Singleton abstract fun bindOrdersRepository(repository: RemoteOrdersRepository): OrdersRepository
}
