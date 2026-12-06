package com.example.grupodorna.data.local

import androidx.room.*
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

internal const val CLIENTS_CACHE_RESOURCE = "CLIENTS_FIRST_PAGE_V1"
internal const val CLIENTS_CACHE_MAX_BYTES = 64 * 1024
internal const val CLIENTS_CACHE_TTL = 15 * 60 * 1000L

@Entity(tableName = "clients_snapshot", primaryKeys = ["userId", "companyId", "contextEpoch", "resourceVersion"])
internal data class ClientsCacheRecord(val userId: Long, val companyId: Long, val contextEpoch: String,
    val resourceVersion: String, val savedAtUtcMillis: Long, val receivedElapsedMillis: Long, val ciphertext: ByteArray) {
    fun authenticatedMetadata(): ByteArray = ByteArrayOutputStream().also { bytes ->
        DataOutputStream(bytes).use {
            it.writeLong(userId); it.writeLong(companyId); it.writeUTF(contextEpoch); it.writeUTF(resourceVersion)
            it.writeLong(savedAtUtcMillis); it.writeLong(receivedElapsedMillis)
        }
    }.toByteArray()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ClientsCacheRecord) return false
        return userId == other.userId && companyId == other.companyId &&
            contextEpoch == other.contextEpoch && resourceVersion == other.resourceVersion &&
            savedAtUtcMillis == other.savedAtUtcMillis &&
            receivedElapsedMillis == other.receivedElapsedMillis &&
            ciphertext.contentEquals(other.ciphertext)
    }

    override fun hashCode(): Int {
        var result = userId.hashCode()
        result = 31 * result + companyId.hashCode()
        result = 31 * result + contextEpoch.hashCode()
        result = 31 * result + resourceVersion.hashCode()
        result = 31 * result + savedAtUtcMillis.hashCode()
        result = 31 * result + receivedElapsedMillis.hashCode()
        result = 31 * result + ciphertext.contentHashCode()
        return result
    }
}

internal interface ClientsSnapshotStore {
    suspend fun find(userId: Long, companyId: Long, epoch: String, resource: String): ClientsCacheRecord?
    suspend fun replace(record: ClientsCacheRecord)
    suspend fun clear()
}

@Dao
internal abstract class ClientsCacheDao : ClientsSnapshotStore {
    @Query("SELECT * FROM clients_snapshot WHERE userId=:userId AND companyId=:companyId AND contextEpoch=:epoch AND resourceVersion=:resource LIMIT 1")
    abstract override suspend fun find(userId: Long, companyId: Long, epoch: String, resource: String): ClientsCacheRecord?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insert(record: ClientsCacheRecord)

    @Query("DELETE FROM clients_snapshot")
    abstract override suspend fun clear()

    @Transaction
    override suspend fun replace(record: ClientsCacheRecord) { clear(); insert(record) }
}

@Database(entities = [ClientsCacheRecord::class], version = 1, exportSchema = false)
internal abstract class ClientsCacheDatabase : RoomDatabase() {
    abstract fun snapshots(): ClientsCacheDao
}
