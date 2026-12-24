package com.example.core.database.stock

import androidx.room.Entity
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
    val notes: String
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
    val defaultCreditDays: Int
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
