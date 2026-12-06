package com.example.grupodorna.di

import android.content.Context
import com.example.grupodorna.core.security.PrivateDocumentOpener
import com.example.grupodorna.data.local.PrivateDocumentCache
import com.example.grupodorna.data.repository.RemoteDocumentsRepository
import com.example.grupodorna.domain.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
object DocumentsModule {
    @Provides @Singleton fun opener(@ApplicationContext context: Context) = PrivateDocumentOpener(context)
    @Provides @Singleton fun files(opener: PrivateDocumentOpener): DocumentFiles = opener
    @Provides @Singleton fun cache(opener: PrivateDocumentOpener): PrivateDocumentCache = opener.cache
    @Provides @Singleton fun repository(remote: RemoteDocumentsRepository): DocumentsRepository = remote
}
