package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PendudukDao {
    @Query("SELECT * FROM penduduk WHERE userId = :userId ORDER BY noUrut ASC, namaLengkap ASC")
    fun observeByUser(userId: String): Flow<List<PendudukEntity>>

    @Query("SELECT COUNT(*) FROM penduduk WHERE userId = :userId")
    suspend fun getCountByUser(userId: String): Int

    @Query("SELECT * FROM penduduk WHERE userId = :userId ORDER BY noUrut ASC, namaLengkap ASC")
    suspend fun getAllByUser(userId: String): List<PendudukEntity>

    @Query("SELECT * FROM penduduk WHERE userId = :userId AND syncPending = 1")
    suspend fun getPendingByUser(userId: String): List<PendudukEntity>

    @Query("SELECT COUNT(*) FROM penduduk WHERE userId = :userId AND syncPending = 1")
    fun observePendingCount(userId: String): Flow<Int>

    @Query("SELECT * FROM penduduk WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getById(id: String, userId: String): PendudukEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PendudukEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PendudukEntity>)

    @Query("UPDATE penduduk SET syncPending = 0 WHERE id = :id AND userId = :userId")
    suspend fun clearSyncPending(id: String, userId: String)

    @Query("DELETE FROM penduduk WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM penduduk WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Transaction
    suspend fun replaceAllForUser(userId: String, items: List<PendudukEntity>) {
        deleteAllForUser(userId)
        if (items.isNotEmpty()) {
            upsertAll(items)
        }
    }

    @Transaction
    suspend fun mergeRemotePreservingPending(
        userId: String,
        remoteItems: List<PendudukEntity>,
        deletedIds: Set<String>
    ) {
        val pendingLocal = getPendingByUser(userId)
        val pendingIds = pendingLocal.map { it.id }.toSet()
        val filteredRemote = remoteItems.filter { it.id !in pendingIds && it.id !in deletedIds }
        deleteAllForUser(userId)
        if (filteredRemote.isNotEmpty()) {
            upsertAll(filteredRemote)
        }
        if (pendingLocal.isNotEmpty()) {
            upsertAll(pendingLocal)
        }
    }
}

@Dao
interface SuratDao {
    @Query("SELECT * FROM surat_pengantar WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeByUser(userId: String): Flow<List<SuratEntity>>

    @Query("SELECT * FROM surat_pengantar WHERE userId = :userId ORDER BY createdAtMillis DESC")
    suspend fun getAllByUser(userId: String): List<SuratEntity>

    @Query("SELECT * FROM surat_pengantar WHERE userId = :userId AND syncPending = 1")
    suspend fun getPendingByUser(userId: String): List<SuratEntity>

    @Query("SELECT COUNT(*) FROM surat_pengantar WHERE userId = :userId AND syncPending = 1")
    fun observePendingCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SuratEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SuratEntity>)

    @Query("UPDATE surat_pengantar SET syncPending = 0 WHERE id = :id AND userId = :userId")
    suspend fun clearSyncPending(id: String, userId: String)

    @Query("DELETE FROM surat_pengantar WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM surat_pengantar WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Transaction
    suspend fun replaceAllForUser(userId: String, items: List<SuratEntity>) {
        deleteAllForUser(userId)
        if (items.isNotEmpty()) {
            upsertAll(items)
        }
    }

    @Transaction
    suspend fun mergeRemotePreservingPending(
        userId: String,
        remoteItems: List<SuratEntity>,
        deletedIds: Set<String>
    ) {
        val pendingLocal = getPendingByUser(userId)
        val pendingIds = pendingLocal.map { it.id }.toSet()
        val filteredRemote = remoteItems.filter { it.id !in pendingIds && it.id !in deletedIds }
        deleteAllForUser(userId)
        if (filteredRemote.isNotEmpty()) {
            upsertAll(filteredRemote)
        }
        if (pendingLocal.isNotEmpty()) {
            upsertAll(pendingLocal)
        }
    }
}

@Dao
interface SyncMetaDao {
    @Query("SELECT * FROM sync_meta WHERE userId = :userId LIMIT 1")
    suspend fun getByUser(userId: String): SyncMetaEntity?

    @Query("SELECT * FROM sync_meta WHERE userId = :userId LIMIT 1")
    fun observeByUser(userId: String): Flow<SyncMetaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: SyncMetaEntity)
}

@Dao
interface DeletedSyncDao {
    @Query("SELECT * FROM deleted_sync WHERE userId = :userId")
    suspend fun getByUser(userId: String): List<DeletedSyncEntity>

    @Query("SELECT COUNT(*) FROM deleted_sync WHERE userId = :userId")
    fun observeCountByUser(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DeletedSyncEntity)

    @Query("DELETE FROM deleted_sync WHERE `key` = :key")
    suspend fun deleteByKey(key: String)
}
