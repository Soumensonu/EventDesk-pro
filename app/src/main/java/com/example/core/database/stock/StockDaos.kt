package com.example.core.database.stock

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryMasterDao {
    @Query("SELECT * FROM inventory_master WHERE isDeleted = 0 ORDER BY category ASC, itemName ASC")
    fun observeAll(): Flow<List<InventoryMasterEntity>>

    @Query("SELECT * FROM inventory_master WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): InventoryMasterEntity?

    @Query("SELECT COUNT(*) FROM inventory_master")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: InventoryMasterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<InventoryMasterEntity>)

    @Query("UPDATE inventory_master SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface VendorDao {
    @Query("SELECT * FROM vendors WHERE isDeleted = 0 ORDER BY vendorName ASC")
    fun observeAll(): Flow<List<VendorEntity>>

    @Query("SELECT * FROM vendors WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VendorEntity?

    @Query("SELECT COUNT(*) FROM vendors")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VendorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VendorEntity>)

    @Query("UPDATE vendors SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface EventStockAllocationDao {
    @Query("SELECT * FROM event_stock_allocations WHERE isDeleted = 0 ORDER BY eventDate ASC, itemName ASC")
    fun observeAll(): Flow<List<EventStockAllocationEntity>>

    @Query("SELECT * FROM event_stock_allocations WHERE eventId = :eventId AND isDeleted = 0 ORDER BY itemName ASC")
    fun observeForEvent(eventId: String): Flow<List<EventStockAllocationEntity>>

    @Query("SELECT * FROM event_stock_allocations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventStockAllocationEntity?

    @Query("SELECT COUNT(*) FROM event_stock_allocations")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventStockAllocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<EventStockAllocationEntity>)

    @Query("UPDATE event_stock_allocations SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface ChallanDao {
    @Query("SELECT * FROM challans WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeAllChallans(): Flow<List<ChallanEntity>>

    @Query("SELECT * FROM challans WHERE eventId = :eventId AND isDeleted = 0 ORDER BY timestamp DESC")
    fun observeChallansForEvent(eventId: String): Flow<List<ChallanEntity>>

    @Query("SELECT * FROM challan_items WHERE isDeleted = 0 ORDER BY itemName ASC")
    fun observeAllChallanItems(): Flow<List<ChallanItemEntity>>

    @Query("SELECT * FROM challan_items WHERE challanId = :challanId AND isDeleted = 0 ORDER BY itemName ASC")
    suspend fun getItemsForChallan(challanId: String): List<ChallanItemEntity>

    @Query("SELECT * FROM challans WHERE id = :id LIMIT 1")
    suspend fun getChallanById(id: String): ChallanEntity?

    @Query("SELECT * FROM challan_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): ChallanItemEntity?

    @Query("SELECT COUNT(*) FROM challans")
    suspend fun countChallans(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallan(entity: ChallanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallans(entities: List<ChallanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(entity: ChallanItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(entities: List<ChallanItemEntity>)
}
