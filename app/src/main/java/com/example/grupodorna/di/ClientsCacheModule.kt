package com.example.grupodorna.di

import android.content.Context
import android.os.SystemClock
import androidx.room.Room
import com.example.grupodorna.core.security.AndroidSessionKeyProvider
import com.example.grupodorna.core.security.ClientsCacheCipher
import com.example.grupodorna.data.local.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module @InstallIn(SingletonComponent::class)
internal object ClientsCacheModule {
    @Provides @Singleton fun database(@ApplicationContext context: Context): ClientsCacheDatabase =
        Room.databaseBuilder(context,ClientsCacheDatabase::class.java,
            File(context.noBackupFilesDir,"clients-cache.v1.db").absolutePath).build()
    @Provides fun store(database: ClientsCacheDatabase): ClientsSnapshotStore = database.snapshots()
    @Provides @Singleton fun cipher(): ClientsCacheCipher =
        ClientsCacheCipher(AndroidSessionKeyProvider("com.example.grupodorna.clients.cache.v1"))
    @Provides fun clock(): ClientsCacheClock = object : ClientsCacheClock {
        override fun elapsedMillis()=SystemClock.elapsedRealtime()
        override fun utcMillis()=System.currentTimeMillis()
    }
    @Provides @Singleton fun cache(store: ClientsSnapshotStore, cipher: ClientsCacheCipher, clock: ClientsCacheClock)=
        ClientsSnapshotCache(store,cipher,clock)
}
