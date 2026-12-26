package com.example.core.database.ops

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_records WHERE isDeleted = 0 ORDER BY sentDate DESC")
    fun observeAll(): Flow<List<MaintenanceRecordEntity>>

    @Query("SELECT COUNT(*) FROM maintenance_records")
    suspend fun countAll(): Int

    @Query("SELECT * FROM maintenance_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MaintenanceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MaintenanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<MaintenanceRecordEntity>)

    @Query("UPDATE maintenance_records SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface VehicleComplianceDao {
    @Query("SELECT * FROM vehicle_compliance WHERE isDeleted = 0 ORDER BY expiryDate ASC")
    fun observeAll(): Flow<List<VehicleComplianceEntity>>

    @Query("SELECT COUNT(*) FROM vehicle_compliance")
    suspend fun countAll(): Int

    @Query("SELECT * FROM vehicle_compliance WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VehicleComplianceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VehicleComplianceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VehicleComplianceEntity>)

    @Query("UPDATE vehicle_compliance SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface ClientProfileDao {
    @Query("SELECT * FROM client_profiles WHERE isDeleted = 0 ORDER BY clientName ASC")
    fun observeAll(): Flow<List<ClientProfileEntity>>

    @Query("SELECT COUNT(*) FROM client_profiles")
    suspend fun countAll(): Int

    @Query("SELECT * FROM client_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ClientProfileEntity?

    @Query("SELECT * FROM client_profiles WHERE isDeleted = 0")
    suspend fun getAll(): List<ClientProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ClientProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ClientProfileEntity>)

    @Query("UPDATE client_profiles SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}
