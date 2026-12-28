package com.example.core.database.stock

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_master")
data class InventoryMasterEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val itemName: String,
    val category: String, // TENT_PANDAL | LIGHTING_SOUND | DECOR_FLORALS | CROCKERY_UTENSILS | FURNITURE | GENERATOR_POWER | CUSTOM
    val ownershipMode: String, // OWN_ONLY | RENT_ONLY | HYBRID
    val totalOwnQty: Int,
    val underRepairQty: Int,
    val writtenOffQty: Int,
    val defaultRentalRate: Long,
    val vendorPenaltyRate: Long,
    val clientRecoveryRate: Long,
    val unit: String, // pcs | set | ft | sqft | pair
    val notes: String,
    // Group 7: Dual Stock Type, Usage & Audit
    val stockType: String = "RETURNABLE_ASSET", // RETURNABLE_ASSET | ONE_TIME_CONSUMABLE
    val purchaseCostPrice: Double = 0.0,
    val clientSellingRate: Double = 0.0,
    val lowStockThreshold: Int = 0,
    val trackingMode: String = "BULK_QUANTITY", // BULK_QUANTITY | SINGLE_ASSET
    val totalEventsUsed: Int = 0,
    val cumulativeDispatchedQty: Int = 0,
    val estimatedLifeEvents: Int = 0,
    val totalRevenueEarned: Double = 0.0,
    val lastAuditDate: Long? = null,
    // Group 12 (Batch 3): Optional QR label override (payload stays deterministic EDP:STK:<id>)
    val qrCodeLabel: String? = null
)

@Entity(tableName = "vendors")
data class VendorEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val vendorName: String,
    val phone: String,
    val category: String,
    val address: String,
    val notes: String,
    val defaultCreditDays: Int,
    // Group 7: Vendor CRM
    val isBackupVendor: Boolean = false,
    val backupForCategory: String? = null,
    val reliabilityScore: Double = 5.0,
    val totalDealsCount: Int = 0,
    val totalFaultsCount: Int = 0
)

@Entity(tableName = "event_stock_allocations")
data class EventStockAllocationEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val subEventId: String?,
    val inventoryItemId: String,
    val itemName: String,
    val totalRequiredQty: Int,
    val ownAllocatedQty: Int,
    val rentedQty: Int,
    val vendorId: String?,
    val vendorName: String,
    val dispatchDate: Long,
    val eventDate: Long,
    val returnDate: Long,
    val cleaningBufferDays: Int,
    val agreedVendorRate: Long,
    val pricingBasis: String, // PER_DAY | PER_EVENT
    val returnDeadline: Long,
    val status: String // PLANNED | DISPATCHED | PARTIAL_RETURN | SHORTAGE_DAMAGE | CLEARED
)

@Entity(tableName = "challans")
data class ChallanEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val challanNumber: String,
    val challanType: String, // OWN_DISPATCH | OWN_RETURN | VENDOR_IN | VENDOR_RETURN
    val vendorId: String?,
    val vendorName: String,
    val vehicleNumber: String,
    val driverPhone: String,
    val supervisorName: String,
    val timestamp: Long,
    val returnDeadline: Long?,
    val status: String, // OPEN | PARTIAL_RETURN | SHORTAGE_DAMAGE | CLEARED
    val proofPhotoUri: String?,
    val notes: String
)

@Entity(tableName = "challan_items")
data class ChallanItemEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val challanId: String,
    val allocationId: String?,
    val inventoryItemId: String,
    val itemName: String,
    val expectedQty: Int,
    val goodQty: Int,
    val damagedQty: Int,
    val missingQty: Int,
    val preExistingDefectNote: String,
    val damagePhotoUri: String?,
    val vendorPenaltyAmount: Long,
    val clientRecoveryAmount: Long,
    val settlementStatus: String // PENDING | PENALTY_APPLIED | REPLACED | WAIVED
)

@Entity(tableName = "stock_transactions")
data class StockTransactionEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val inventoryItemId: String,
    val transactionType: String, // PURCHASE_IN | CONSUMABLE_OUT | AUDIT_ADJUSTMENT_LOST | AUDIT_ADJUSTMENT_FOUND | SCRAP | DISPATCH_COUNT
    val quantityDelta: Int,
    val unitPrice: Double,
    val supplierName: String,
    val eventId: String?,
    val note: String,
    val timestamp: Long
)

@Entity(tableName = "vendor_catalog_items")
data class VendorCatalogItemEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val vendorId: String,
    val itemName: String,
    val unit: String,
    val currentRate: Double,
    val currentRateDate: Long,
    val previousRate: Double?,
    val previousRateDate: Long?,
    val notes: String
)

@Entity(tableName = "vendor_price_history")
data class VendorPriceHistoryEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val vendorId: String,
    val catalogItemId: String,
    val itemName: String,
    val rate: Double,
    val effectiveDate: Long,
    val eventId: String?,
    val source: String, // MANUAL_UPDATE | EVENT_CHALLAN
    val note: String
)

@Entity(tableName = "vendor_incidents")
data class VendorIncidentEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val vendorId: String,
    val eventId: String?,
    val incidentType: String, // LATE_DELIVERY | SHORT_QUANTITY | DAMAGED_ITEM | LAST_MINUTE_CANCEL | RATE_DISPUTE | OTHER
    val severity: String, // LOW | MEDIUM | HIGH
    val description: String,
    val photoUri: String?,
    val incidentDate: Long
)

// ---- GROUP 12 (MARKET-LEADER BATCH 3): KITS / COMBO PACKS & LINKED LINE ITEMS ----

@Entity(
    tableName = "stock_kits",
    indices = [Index(value = ["category"]), Index(value = ["isActive"])]
)
data class StockKitEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val name: String,
    val category: String,
    val description: String = "",
    val isActive: Boolean = true
)

@Entity(
    tableName = "stock_kit_items",
    indices = [Index(value = ["kitId"]), Index(value = ["stockItemId"])]
)
data class StockKitItemEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val kitId: String,
    val stockItemId: String,
    val defaultQty: Double,
    val notes: String = ""
)

@Entity(
    tableName = "event_linked_items",
    indices = [Index(value = ["eventId"]), Index(value = ["stockItemId"])]
)
data class EventLinkedItemEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val stockItemId: String,
    val ratioPerGuest: Double,
    val roundUpMode: String = "CEIL", // CEIL | EXACT
    val isAutoScaled: Boolean = true,
    val manualOverrideQty: Double? = null
)
