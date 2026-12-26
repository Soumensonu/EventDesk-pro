package com.example.core.database.catering

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "catering_sessions")
data class CateringSessionEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val subEventId: String?,
    val sessionName: String,
    val cateringMode: String, // FULL_CATERING | LABOR_CONTRACT | OUTSOURCED_VENDOR
    val serviceStyle: String, // BUFFET | SIT_DOWN | HYBRID
    val confirmedGuests: Int,
    val bufferType: String, // NONE | PERCENT | FIXED
    val bufferValue: Int,
    val nonVegPercent: Int,
    val vegPercent: Int,
    val sitDownBatchCapacity: Int,
    val vipSitDownGuests: Int,
    val clientPlateRate: Long,
    val vendorPlateRate: Long,
    val laborContractRate: Long,
    val isBaseGroceryLocked: Boolean,
    val currentSitDownBatch: Int,
    val staffWagesLogged: Long,
    val staffPresentCount: Int,
    val outsourcedMenuSummary: String
)

@Entity(tableName = "recipe_master")
data class RecipeMasterEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val name: String,
    val category: String, // STARTER | MAIN_COURSE | RICE_BREAD | DAL_CURRY | DESSERT | BEVERAGE
    val regionTag: String, // BENGALI | NORTH_INDIAN | SOUTH_INDIAN | ODIA | PAN_INDIA
    val dietTag: String, // ALL | NON_VEG_ONLY | VEG_ONLY
    val baseGuestCount: Int,
    val isDefaultSeeded: Boolean,
    val isCustom: Boolean
)

@Entity(tableName = "recipe_ingredients")
data class RecipeIngredientEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val recipeId: String,
    val ingredientName: String,
    val quantityForBase: Double,
    val unit: String, // kg | g | L | ml | pcs | pkt | tin | jar
    val shopCategory: String, // GROCERY_SPICES | FRESH_VEG_FRUITS | MEAT_FISH_EGGS | DAIRY_SWEETS | FUEL_CONSUMABLES
    val prepNote: String
)

@Entity(tableName = "session_dishes")
data class SessionDishEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val sessionId: String,
    val recipeId: String,
    val overrideDietTag: String?,
    val customMultiplier: Double
)

@Entity(tableName = "live_counters")
data class LiveCounterEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val sessionId: String,
    val counterName: String,
    val counterMode: String, // VENDOR_OUTSOURCED | OWN_COUNTER
    val attachmentPercent: Int,
    val vendorPricingType: String, // FIXED_CONTRACT | PER_UNIT
    val rate: Long,
    val estimatedUnits: Int,
    val notes: String
)

@Entity(tableName = "grocery_batches")
data class GroceryBatchEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val sessionId: String,
    val batchType: String, // BASE_LIST | DELTA_EXTRA_GUESTS
    val guestCountCovered: Int,
    val label: String,
    val createdAt: Long,
    val isLocked: Boolean
)

@Entity(tableName = "grocery_items")
data class GroceryItemEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val batchId: String,
    val sessionId: String,
    val ingredientName: String,
    val shopCategory: String,
    val autoCalculatedQty: Double,
    val unit: String,
    val manualAdjustedQty: Double?,
    val actualPurchasedCost: Long,
    val billPhotoUri: String?,
    val isPurchased: Boolean,
    val prepNote: String,
    val pantryDeductedQty: Double
)

@Entity(tableName = "plate_count_logs")
data class PlateCountLogEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val sessionId: String,
    val deltaPlates: Int,
    val batchNumber: Int,
    val note: String,
    val loggedByRole: String,
    val loggedByName: String,
    val timestamp: Long
)

@Entity(tableName = "leftover_settlements")
data class LeftoverSettlementEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val sessionId: String,
    val itemName: String,
    val quantity: Double,
    val unit: String,
    val estimatedValue: Long,
    val settlementAction: String, // RETURNED_TO_VENDOR | MOVED_TO_OWN_PANTRY | HANDED_TO_CLIENT
    val notes: String
)

@Entity(tableName = "own_pantry_stock")
data class OwnPantryStockEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val itemName: String,
    val availableQty: Double,
    val unit: String,
    val lastUpdated: Long
)

@Entity(tableName = "catering_rules")
data class CateringRulesEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val buffetStaffPerGuests: Int,
    val sitDownStaffPerBatchGuests: Int,
    val sitDownCleanersPerBatch: Int,
    val buffetPlateBufferMultiplier: Double,
    val gasCylinder19KgPerGuests: Int,
    val waterJar20LPerGuests: Int,
    val coalKgPerTandoorSession: Int,
    val chafingDishFuelGelPer2Hrs: Int
)

@Entity(tableName = "recipe_regions")
data class RecipeRegionEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val regionName: String,
    val isDefault: Boolean,
    val isCustom: Boolean,
    val sortOrder: Int
)
