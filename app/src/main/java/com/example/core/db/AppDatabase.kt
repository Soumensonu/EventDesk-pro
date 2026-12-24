package com.example.core.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.database.catering.CateringRulesDao
import com.example.core.database.catering.CateringRulesEntity
import com.example.core.database.catering.CateringSessionDao
import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.catering.GroceryBatchEntity
import com.example.core.database.catering.GroceryDao
import com.example.core.database.catering.GroceryItemEntity
import com.example.core.database.catering.LeftoverPantryDao
import com.example.core.database.catering.LeftoverSettlementEntity
import com.example.core.database.catering.LiveCounterDao
import com.example.core.database.catering.LiveCounterEntity
import com.example.core.database.catering.OwnPantryStockEntity
import com.example.core.database.catering.PlateCountLogDao
import com.example.core.database.catering.PlateCountLogEntity
import com.example.core.database.catering.RecipeDao
import com.example.core.database.catering.RecipeIngredientEntity
import com.example.core.database.catering.RecipeMasterEntity
import com.example.core.database.catering.SessionDishDao
import com.example.core.database.catering.SessionDishEntity

@Database(
    entities = [
        EventEntity::class,
        BusinessModuleEntity::class,
        PettyCashEntity::class,
        TeamMemberEntity::class,
        MasterLibraryEntity::class,
        SyncOutboxEntity::class,
        AuditLogEntity::class,
        // Group 2 Catering Entities
        CateringSessionEntity::class,
        RecipeMasterEntity::class,
        RecipeIngredientEntity::class,
        SessionDishEntity::class,
        LiveCounterEntity::class,
        GroceryBatchEntity::class,
        GroceryItemEntity::class,
        PlateCountLogEntity::class,
        LeftoverSettlementEntity::class,
        OwnPantryStockEntity::class,
        CateringRulesEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun businessModuleDao(): BusinessModuleDao
    abstract fun pettyCashDao(): PettyCashDao
    abstract fun teamMemberDao(): TeamMemberDao
    abstract fun masterLibraryDao(): MasterLibraryDao
    abstract fun syncOutboxDao(): SyncOutboxDao
    abstract fun auditLogDao(): AuditLogDao

    // Group 2 Catering DAOs
    abstract fun cateringSessionDao(): CateringSessionDao
    abstract fun recipeDao(): RecipeDao
    abstract fun sessionDishDao(): SessionDishDao
    abstract fun liveCounterDao(): LiveCounterDao
    abstract fun groceryDao(): GroceryDao
    abstract fun plateCountLogDao(): PlateCountLogDao
    abstract fun leftoverPantryDao(): LeftoverPantryDao
    abstract fun cateringRulesDao(): CateringRulesDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS catering_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        subEventId TEXT,
                        sessionName TEXT NOT NULL,
                        cateringMode TEXT NOT NULL,
                        serviceStyle TEXT NOT NULL,
                        confirmedGuests INTEGER NOT NULL,
                        bufferType TEXT NOT NULL,
                        bufferValue INTEGER NOT NULL,
                        nonVegPercent INTEGER NOT NULL,
                        vegPercent INTEGER NOT NULL,
                        sitDownBatchCapacity INTEGER NOT NULL,
                        vipSitDownGuests INTEGER NOT NULL,
                        clientPlateRate INTEGER NOT NULL,
                        vendorPlateRate INTEGER NOT NULL,
                        laborContractRate INTEGER NOT NULL,
                        isBaseGroceryLocked INTEGER NOT NULL,
                        currentSitDownBatch INTEGER NOT NULL,
                        staffWagesLogged INTEGER NOT NULL,
                        staffPresentCount INTEGER NOT NULL,
                        outsourcedMenuSummary TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recipe_master (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        regionTag TEXT NOT NULL,
                        dietTag TEXT NOT NULL,
                        baseGuestCount INTEGER NOT NULL,
                        isDefaultSeeded INTEGER NOT NULL,
                        isCustom INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recipe_ingredients (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        recipeId TEXT NOT NULL,
                        ingredientName TEXT NOT NULL,
                        quantityForBase REAL NOT NULL,
                        unit TEXT NOT NULL,
                        shopCategory TEXT NOT NULL,
                        prepNote TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS session_dishes (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        sessionId TEXT NOT NULL,
                        recipeId TEXT NOT NULL,
                        overrideDietTag TEXT,
                        customMultiplier REAL NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS live_counters (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        sessionId TEXT NOT NULL,
                        counterName TEXT NOT NULL,
                        counterMode TEXT NOT NULL,
                        attachmentPercent INTEGER NOT NULL,
                        vendorPricingType TEXT NOT NULL,
                        rate INTEGER NOT NULL,
                        estimatedUnits INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS grocery_batches (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        sessionId TEXT NOT NULL,
                        batchType TEXT NOT NULL,
                        guestCountCovered INTEGER NOT NULL,
                        label TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        isLocked INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS grocery_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        batchId TEXT NOT NULL,
                        sessionId TEXT NOT NULL,
                        ingredientName TEXT NOT NULL,
                        shopCategory TEXT NOT NULL,
                        autoCalculatedQty REAL NOT NULL,
                        unit TEXT NOT NULL,
                        manualAdjustedQty REAL,
                        actualPurchasedCost INTEGER NOT NULL,
                        billPhotoUri TEXT,
                        isPurchased INTEGER NOT NULL,
                        prepNote TEXT NOT NULL,
                        pantryDeductedQty REAL NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS plate_count_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        sessionId TEXT NOT NULL,
                        deltaPlates INTEGER NOT NULL,
                        batchNumber INTEGER NOT NULL,
                        note TEXT NOT NULL,
                        loggedByRole TEXT NOT NULL,
                        loggedByName TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS leftover_settlements (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        sessionId TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        unit TEXT NOT NULL,
                        estimatedValue INTEGER NOT NULL,
                        settlementAction TEXT NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS own_pantry_stock (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        itemName TEXT NOT NULL,
                        availableQty REAL NOT NULL,
                        unit TEXT NOT NULL,
                        lastUpdated INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS catering_rules (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        buffetStaffPerGuests INTEGER NOT NULL,
                        sitDownStaffPerBatchGuests INTEGER NOT NULL,
                        sitDownCleanersPerBatch INTEGER NOT NULL,
                        buffetPlateBufferMultiplier REAL NOT NULL,
                        gasCylinder19KgPerGuests INTEGER NOT NULL,
                        waterJar20LPerGuests INTEGER NOT NULL,
                        coalKgPerTandoorSession INTEGER NOT NULL,
                        chafingDishFuelGelPer2Hrs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "eventdesk_pro_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
