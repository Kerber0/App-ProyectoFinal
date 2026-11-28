package com.example.grupodorna.di

import com.example.grupodorna.core.network.AndroidConnectivityObserver
import com.example.grupodorna.domain.repository.ConnectivityObserver
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
internal abstract class ConnectivityModule {
    @Binds @Singleton abstract fun connectivity(observer: AndroidConnectivityObserver): ConnectivityObserver
}
