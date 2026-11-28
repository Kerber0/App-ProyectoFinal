package com.example.grupodorna.di

import com.example.grupodorna.core.security.AndroidSessionKeyProvider
import com.example.grupodorna.core.security.SessionTokenCipher
import com.example.grupodorna.data.local.KeystoreSessionTokenStore
import com.example.grupodorna.data.session.SessionManager
import com.example.grupodorna.domain.repository.SessionStateProvider
import com.example.grupodorna.domain.repository.SessionTokenStore
import com.example.grupodorna.domain.repository.SessionAuthorizationClock
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SessionModule {
    @Binds
    @Singleton
    abstract fun bindSessionStateProvider(implementation: SessionManager): SessionStateProvider

    @Binds
    @Singleton
    abstract fun bindTokenStore(implementation: KeystoreSessionTokenStore): SessionTokenStore

    companion object {
        @Provides fun provideAuthorizationClock(): SessionAuthorizationClock =
            SessionAuthorizationClock { android.os.SystemClock.elapsedRealtime() }

        @Provides
        @Singleton
        fun provideCipher(keys: AndroidSessionKeyProvider): SessionTokenCipher = SessionTokenCipher(keys)
    }
}
