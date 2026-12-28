package com.example.core.database.ops

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelTripDao {
    @Query("SELECT * FROM fuel_trip_logs WHERE isDeleted = 0 ORDER BY logDate DESC, updatedAt DESC")
    fun observeAllLogs(): Flow<List<FuelTripLogEntity>>

    @Query("SELECT * FROM fuel_trip_logs WHERE isDeleted = 0 AND eventId = :eventId ORDER BY logDate DESC, updatedAt DESC")
    fun observeLogsForEvent(eventId: String): Flow<List<FuelTripLogEntity>>

    @Query("SELECT * FROM fuel_trip_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FuelTripLogEntity?

    @Query("SELECT COUNT(*) FROM fuel_trip_logs")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: FuelTripLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<FuelTripLogEntity>)

    @Query("UPDATE fuel_trip_logs SET isDeleted = 1, updatedAt = :updatedAt, updatedBy = :updatedBy, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long, updatedBy: String)
}

@Dao
interface GuestPassDao {
    @Query("SELECT * FROM guest_passes WHERE isDeleted = 0 ORDER BY eventId ASC, passTier ASC, guestName ASC")
    fun observeAllPasses(): Flow<List<GuestPassEntity>>

    @Query("SELECT * FROM guest_passes WHERE isDeleted = 0 AND eventId = :eventId ORDER BY isCheckedIn ASC, passTier ASC, guestName ASC")
    fun observePassesForEvent(eventId: String): Flow<List<GuestPassEntity>>

    @Query("SELECT * FROM guest_passes WHERE isDeleted = 0 AND qrCodeToken = :token LIMIT 1")
    suspend fun findByToken(token: String): GuestPassEntity?

    @Query("SELECT * FROM guest_passes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GuestPassEntity?

    @Query("SELECT COUNT(*) FROM guest_passes")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pass: GuestPassEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(passes: List<GuestPassEntity>)

    @Query("UPDATE guest_passes SET isCheckedIn = :checkedIn, checkedInAt = :checkedInAt, updatedAt = :updatedAt, updatedBy = :updatedBy, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun setCheckedIn(id: String, checkedIn: Boolean, checkedInAt: Long?, updatedAt: Long, updatedBy: String)

    @Query("UPDATE guest_passes SET isDeleted = 1, updatedAt = :updatedAt, updatedBy = :updatedBy, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long, updatedBy: String)
}
