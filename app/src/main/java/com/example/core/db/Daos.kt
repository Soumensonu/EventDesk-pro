package com.example.core.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<EventEntity>>

    @Query("SELECT COUNT(*) FROM events")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<EventEntity>)

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventEntity?
}

@Dao
interface BusinessModuleDao {
    @Query("SELECT * FROM business_modules WHERE isDeleted = 0")
    fun observeAll(): Flow<List<BusinessModuleEntity>>

    @Query("SELECT COUNT(*) FROM business_modules")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BusinessModuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BusinessModuleEntity>)
}

@Dao
interface PettyCashDao {
    @Query("SELECT * FROM petty_cash WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PettyCashEntity>>

    @Query("SELECT COUNT(*) FROM petty_cash")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PettyCashEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PettyCashEntity>)
}

@Dao
interface TeamMemberDao {
    @Query("SELECT * FROM team_members WHERE isDeleted = 0 ORDER BY isTemporary ASC, name ASC")
    fun observeAll(): Flow<List<TeamMemberEntity>>

    @Query("SELECT COUNT(*) FROM team_members")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TeamMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TeamMemberEntity>)
}

@Dao
interface MasterLibraryDao {
    @Query("SELECT * FROM master_library WHERE isDeleted = 0 ORDER BY type ASC, name ASC")
    fun observeAll(): Flow<List<MasterLibraryEntity>>

    @Query("SELECT COUNT(*) FROM master_library")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MasterLibraryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<MasterLibraryEntity>)

    @Query("DELETE FROM master_library")
    suspend fun clearAll()
}

@Dao
interface SyncOutboxDao {
    @Query("SELECT * FROM sync_outbox_queue WHERE isDeleted = 0 ORDER BY createdAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<SyncOutboxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(entity: SyncOutboxEntity)

    @Query("UPDATE sync_outbox_queue SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markAllSynced()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs WHERE isDeleted = 0 ORDER BY timestamp DESC LIMIT 60")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AuditLogEntity)
}
