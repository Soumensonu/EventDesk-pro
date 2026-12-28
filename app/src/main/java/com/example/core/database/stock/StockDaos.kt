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

@Dao
interface StockTransactionDao {
    @Query("SELECT * FROM stock_transactions WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<StockTransactionEntity>>

    @Query("SELECT * FROM stock_transactions WHERE inventoryItemId = :itemId AND isDeleted = 0 ORDER BY timestamp DESC")
    fun observeForItem(itemId: String): Flow<List<StockTransactionEntity>>

    @Query("SELECT COUNT(*) FROM stock_transactions WHERE note LIKE :marker AND isDeleted = 0")
    suspend fun countByMarker(marker: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: StockTransactionEntity)
}

@Dao
interface VendorCatalogDao {
    @Query("SELECT * FROM vendor_catalog_items WHERE isDeleted = 0 ORDER BY itemName ASC")
    fun observeAll(): Flow<List<VendorCatalogItemEntity>>

    @Query("SELECT * FROM vendor_catalog_items WHERE vendorId = :vendorId AND isDeleted = 0 ORDER BY itemName ASC")
    fun observeForVendor(vendorId: String): Flow<List<VendorCatalogItemEntity>>

    @Query("SELECT * FROM vendor_catalog_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VendorCatalogItemEntity?

    @Query("SELECT * FROM vendor_catalog_items WHERE vendorId = :vendorId AND LOWER(itemName) = LOWER(:itemName) AND isDeleted = 0 LIMIT 1")
    suspend fun findByVendorAndItem(vendorId: String, itemName: String): VendorCatalogItemEntity?

    @Query("SELECT COUNT(*) FROM vendor_catalog_items")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VendorCatalogItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VendorCatalogItemEntity>)

    @Query("UPDATE vendor_catalog_items SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface VendorPriceHistoryDao {
    @Query("SELECT * FROM vendor_price_history WHERE isDeleted = 0 ORDER BY effectiveDate DESC")
    fun observeAll(): Flow<List<VendorPriceHistoryEntity>>

    @Query("SELECT * FROM vendor_price_history WHERE vendorId = :vendorId AND isDeleted = 0 ORDER BY effectiveDate DESC")
    fun observeForVendor(vendorId: String): Flow<List<VendorPriceHistoryEntity>>

    @Query("SELECT COUNT(*) FROM vendor_price_history")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: VendorPriceHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VendorPriceHistoryEntity>)
}

@Dao
interface VendorIncidentDao {
    @Query("SELECT * FROM vendor_incidents WHERE isDeleted = 0 ORDER BY incidentDate DESC")
    fun observeAll(): Flow<List<VendorIncidentEntity>>

    @Query("SELECT * FROM vendor_incidents WHERE vendorId = :vendorId AND isDeleted = 0 ORDER BY incidentDate DESC")
    suspend fun getForVendor(vendorId: String): List<VendorIncidentEntity>

    @Query("SELECT COUNT(*) FROM vendor_incidents")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VendorIncidentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<VendorIncidentEntity>)

    @Query("UPDATE vendor_incidents SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface StockKitDao {
    @Query("SELECT * FROM stock_kits WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeAllKits(): Flow<List<StockKitEntity>>

    @Query("SELECT * FROM stock_kits WHERE id = :id AND isDeleted = 0 LIMIT 1")
    suspend fun getKitById(id: String): StockKitEntity?

    @Query("SELECT COUNT(*) FROM stock_kits")
    suspend fun countKits(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKit(entity: StockKitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKits(entities: List<StockKitEntity>)

    @Query("UPDATE stock_kits SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteKit(id: String, now: Long)

    @Query("SELECT * FROM stock_kit_items WHERE isDeleted = 0 ORDER BY kitId ASC")
    fun observeAllKitItems(): Flow<List<StockKitItemEntity>>

    @Query("SELECT * FROM stock_kit_items WHERE kitId = :kitId AND isDeleted = 0")
    suspend fun getItemsForKit(kitId: String): List<StockKitItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKitItems(entities: List<StockKitItemEntity>)

    @Query("UPDATE stock_kit_items SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE kitId = :kitId")
    suspend fun softDeleteItemsForKit(kitId: String, now: Long)

    @Query("UPDATE stock_kit_items SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteKitItem(id: String, now: Long)
}

@Dao
interface EventLinkedItemDao {
    @Query("SELECT * FROM event_linked_items WHERE isDeleted = 0 ORDER BY eventId ASC, id ASC")
    fun observeAll(): Flow<List<EventLinkedItemEntity>>

    @Query("SELECT * FROM event_linked_items WHERE eventId = :eventId AND isDeleted = 0")
    suspend fun getForEvent(eventId: String): List<EventLinkedItemEntity>

    @Query("SELECT * FROM event_linked_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventLinkedItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EventLinkedItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<EventLinkedItemEntity>)

    @Query("UPDATE event_linked_items SET isDeleted = 1, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}
