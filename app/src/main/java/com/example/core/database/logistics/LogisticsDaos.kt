package com.example.core.database.logistics

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GuestDao {
    @Query("SELECT * FROM guests WHERE isDeleted = 0 ORDER BY isVip DESC, guestName ASC")
    fun observeAll(): Flow<List<GuestEntity>>

    @Query("SELECT COUNT(*) FROM guests")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<GuestEntity>)

    @Query("UPDATE guests SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface LodgingPropertyDao {
    @Query("SELECT * FROM lodging_properties WHERE isDeleted = 0 ORDER BY hotelName ASC")
    fun observeAll(): Flow<List<LodgingPropertyEntity>>

    @Query("SELECT COUNT(*) FROM lodging_properties")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LodgingPropertyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<LodgingPropertyEntity>)

    @Query("UPDATE lodging_properties SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface RoomAllocationDao {
    @Query("SELECT * FROM room_allocations WHERE isDeleted = 0 ORDER BY roomNumber ASC")
    fun observeAll(): Flow<List<RoomAllocationEntity>>

    @Query("SELECT COUNT(*) FROM room_allocations")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RoomAllocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<RoomAllocationEntity>)

    @Query("UPDATE room_allocations SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface VehicleBookingDao {
    @Query("SELECT * FROM vehicle_bookings WHERE isDeleted = 0 ORDER BY vehicleType ASC, vehicleNumber ASC")
    fun observeAll(): Flow<List<VehicleBookingEntity>>

    @Query("SELECT COUNT(*) FROM vehicle_bookings")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VehicleBookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<VehicleBookingEntity>)

    @Query("UPDATE vehicle_bookings SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface TripScheduleDao {
    @Query("SELECT * FROM trip_schedules WHERE isDeleted = 0 ORDER BY scheduledTime ASC")
    fun observeAll(): Flow<List<TripScheduleEntity>>

    @Query("SELECT COUNT(*) FROM trip_schedules")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TripScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TripScheduleEntity>)

    @Query("UPDATE trip_schedules SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface PrintingOrderDao {
    @Query("SELECT * FROM printing_orders WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PrintingOrderEntity>>

    @Query("SELECT COUNT(*) FROM printing_orders")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PrintingOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PrintingOrderEntity>)

    @Query("UPDATE printing_orders SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface EventChecklistDao {
    @Query("SELECT * FROM event_checklists WHERE isDeleted = 0 ORDER BY isCompleted ASC, COALESCE(dueDateTime, 9999999999999) ASC")
    fun observeAll(): Flow<List<EventChecklistEntity>>

    @Query("SELECT COUNT(*) FROM event_checklists")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: EventChecklistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<EventChecklistEntity>)

    @Query("UPDATE event_checklists SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface FinanceSyncRecordDao {
    @Query("SELECT * FROM finance_sync_records WHERE isDeleted = 0 ORDER BY syncedAt DESC")
    fun observeAll(): Flow<List<FinanceSyncRecordEntity>>

    @Query("SELECT * FROM finance_sync_records WHERE eventId = :eventId AND isDeleted = 0 LIMIT 1")
    suspend fun getForEvent(eventId: String): FinanceSyncRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FinanceSyncRecordEntity)
}
