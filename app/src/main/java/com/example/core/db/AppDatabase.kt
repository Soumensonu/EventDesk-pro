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
import com.example.core.database.stock.ChallanDao
import com.example.core.database.stock.ChallanEntity
import com.example.core.database.stock.ChallanItemEntity
import com.example.core.database.stock.EventStockAllocationDao
import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.database.stock.InventoryMasterDao
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.StockTransactionDao
import com.example.core.database.stock.StockTransactionEntity
import com.example.core.database.stock.VendorCatalogDao
import com.example.core.database.stock.VendorCatalogItemEntity
import com.example.core.database.stock.VendorDao
import com.example.core.database.stock.VendorEntity
import com.example.core.database.stock.VendorIncidentDao
import com.example.core.database.stock.VendorIncidentEntity
import com.example.core.database.stock.VendorPriceHistoryDao
import com.example.core.database.stock.VendorPriceHistoryEntity
import com.example.core.database.stock.StockKitEntity
import com.example.core.database.stock.StockKitItemEntity
import com.example.core.database.stock.EventLinkedItemEntity
import com.example.core.database.stock.StockKitDao
import com.example.core.database.stock.EventLinkedItemDao
import com.example.core.database.catering.RecipeRegionDao
import com.example.core.database.catering.RecipeRegionEntity
import com.example.core.database.logistics.EventChecklistDao
import com.example.core.database.logistics.EventChecklistEntity
import com.example.core.database.logistics.FinanceSyncRecordDao
import com.example.core.database.logistics.FinanceSyncRecordEntity
import com.example.core.database.logistics.GuestDao
import com.example.core.database.logistics.GuestEntity
import com.example.core.database.logistics.LodgingPropertyDao
import com.example.core.database.logistics.LodgingPropertyEntity
import com.example.core.database.logistics.PrintingOrderDao
import com.example.core.database.logistics.PrintingOrderEntity
import com.example.core.database.logistics.RoomAllocationDao
import com.example.core.database.logistics.RoomAllocationEntity
import com.example.core.database.logistics.TripScheduleDao
import com.example.core.database.logistics.TripScheduleEntity
import com.example.core.database.logistics.VehicleBookingDao
import com.example.core.database.logistics.VehicleBookingEntity
import com.example.core.database.finance.ClientQuotationDao
import com.example.core.database.finance.ClientQuotationEntity
import com.example.core.database.finance.LedgerEntryDao
import com.example.core.database.finance.LedgerEntryEntity
import com.example.core.database.finance.PaymentSlabDao
import com.example.core.database.finance.PaymentSlabEntity
import com.example.core.database.finance.PettyCashWalletDao
import com.example.core.database.finance.PettyCashWalletEntity
import com.example.core.database.finance.StaffAttendanceDao
import com.example.core.database.finance.StaffAttendanceEntity
import com.example.core.sync.MediaUploadQueueDao
import com.example.core.sync.MediaUploadQueueEntity
import com.example.core.database.ops.ClientProfileDao
import com.example.core.database.ops.ClientProfileEntity
import com.example.core.database.ops.MaintenanceDao
import com.example.core.database.ops.MaintenanceRecordEntity
import com.example.core.database.ops.VehicleComplianceDao
import com.example.core.database.ops.VehicleComplianceEntity
import com.example.core.database.crm.LeadDao
import com.example.core.database.crm.LeadEntity
import com.example.core.database.crm.QuotePackageEntity
import com.example.core.database.team.CrewAssignmentEntity
import com.example.core.database.team.CrewDao
import com.example.core.database.team.CrewMemberEntity
import com.example.core.database.proof.DocumentSignatureEntity
import com.example.core.database.proof.ProofDao
import com.example.core.database.proof.ProofPhotoEntity
import com.example.core.database.events.ScheduleDao
import com.example.core.database.events.SubEventEntity
import com.example.core.database.events.TimelineCueEntity
import com.example.core.database.ops.FuelTripDao
import com.example.core.database.ops.FuelTripLogEntity
import com.example.core.database.ops.GuestPassDao
import com.example.core.database.ops.GuestPassEntity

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
        CateringRulesEntity::class,
        // Group 3 Stock & Challan Entities
        InventoryMasterEntity::class,
        VendorEntity::class,
        EventStockAllocationEntity::class,
        ChallanEntity::class,
        ChallanItemEntity::class,
        // Group 4 Finance Sync Bridge Entity
        FinanceSyncRecordEntity::class,
        // Group 5 Logistics, Fleet, Printing & Checklists Entities
        GuestEntity::class,
        LodgingPropertyEntity::class,
        RoomAllocationEntity::class,
        VehicleBookingEntity::class,
        TripScheduleEntity::class,
        PrintingOrderEntity::class,
        EventChecklistEntity::class,
        // Group 4 Complete Finance Engine Entities
        ClientQuotationEntity::class,
        PaymentSlabEntity::class,
        LedgerEntryEntity::class,
        PettyCashWalletEntity::class,
        StaffAttendanceEntity::class,
        // Group 6 Sync Media Queue
        MediaUploadQueueEntity::class,
        // Group 7 Dual Stock, Vendor CRM & Editable Recipe Regions
        StockTransactionEntity::class,
        VendorCatalogItemEntity::class,
        VendorPriceHistoryEntity::class,
        VendorIncidentEntity::class,
        RecipeRegionEntity::class,
        // Group 8 Maintenance, Vehicle Compliance & Client CRM
        MaintenanceRecordEntity::class,
        VehicleComplianceEntity::class,
        ClientProfileEntity::class,
        // Group 9 Team Planning & Crew Scheduling
        CrewMemberEntity::class,
        CrewAssignmentEntity::class,
        // Group 10 Market-Leader Batch 1: Leads & 3-Tier Quotes
        LeadEntity::class,
        QuotePackageEntity::class,
        // Group 11 Market-Leader Batch 2: Signatures & Before/After Photo Proof
        DocumentSignatureEntity::class,
        ProofPhotoEntity::class,
        // Group 12 Market-Leader Batch 3: Kits, QR Labels & Guest-Count Linked Items
        StockKitEntity::class,
        StockKitItemEntity::class,
        EventLinkedItemEntity::class,
        // Group 13 Market-Leader Batch 4: Sub-Events & Auto-Shifting Timeline Cues
        SubEventEntity::class,
        TimelineCueEntity::class,
        // Group 14 Market-Leader Batch 5: Fuel/Trip Logs & Offline QR Guest Passes
        FuelTripLogEntity::class,
        GuestPassEntity::class
    ],
    version = 15,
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

    // Group 3 Stock & Challan DAOs
    abstract fun inventoryMasterDao(): InventoryMasterDao
    abstract fun vendorDao(): VendorDao
    abstract fun eventStockAllocationDao(): EventStockAllocationDao
    abstract fun challanDao(): ChallanDao

    // Group 5 Logistics, Fleet, Printing & Checklists DAOs
    abstract fun guestDao(): GuestDao
    abstract fun lodgingPropertyDao(): LodgingPropertyDao
    abstract fun roomAllocationDao(): RoomAllocationDao
    abstract fun vehicleBookingDao(): VehicleBookingDao
    abstract fun tripScheduleDao(): TripScheduleDao
    abstract fun printingOrderDao(): PrintingOrderDao
    abstract fun eventChecklistDao(): EventChecklistDao
    abstract fun financeSyncRecordDao(): FinanceSyncRecordDao

    // Group 4 Finance Engine DAOs
    abstract fun clientQuotationDao(): ClientQuotationDao
    abstract fun paymentSlabDao(): PaymentSlabDao
    abstract fun ledgerEntryDao(): LedgerEntryDao
    abstract fun pettyCashWalletDao(): PettyCashWalletDao
    abstract fun staffAttendanceDao(): StaffAttendanceDao
    abstract fun mediaUploadQueueDao(): MediaUploadQueueDao

    // Group 7 DAOs
    abstract fun stockTransactionDao(): StockTransactionDao
    abstract fun vendorCatalogDao(): VendorCatalogDao
    abstract fun vendorPriceHistoryDao(): VendorPriceHistoryDao
    abstract fun vendorIncidentDao(): VendorIncidentDao
    abstract fun recipeRegionDao(): RecipeRegionDao

    // Group 8 DAOs
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun vehicleComplianceDao(): VehicleComplianceDao
    abstract fun clientProfileDao(): ClientProfileDao

    // Group 9 Team Planning DAO
    abstract fun crewDao(): CrewDao

    // Group 10 Leads & Quotes DAO
    abstract fun leadDao(): LeadDao

    // Group 11 Signatures & Photo Proofs DAO
    abstract fun proofDao(): ProofDao

    // Group 12 Kits & Event Linked Items DAOs
    abstract fun stockKitDao(): StockKitDao
    abstract fun eventLinkedItemDao(): EventLinkedItemDao

    // Group 13 Sub-Events & Timeline Cues DAO
    abstract fun scheduleDao(): ScheduleDao

    // Group 14 Fuel/Trip Logs & Offline QR Guest Passes DAOs
    abstract fun fuelTripDao(): FuelTripDao
    abstract fun guestPassDao(): GuestPassDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS inventory_master (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        itemName TEXT NOT NULL,
                        category TEXT NOT NULL,
                        ownershipMode TEXT NOT NULL,
                        totalOwnQty INTEGER NOT NULL,
                        underRepairQty INTEGER NOT NULL,
                        writtenOffQty INTEGER NOT NULL,
                        defaultRentalRate INTEGER NOT NULL,
                        vendorPenaltyRate INTEGER NOT NULL,
                        clientRecoveryRate INTEGER NOT NULL,
                        unit TEXT NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vendors (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        vendorName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        category TEXT NOT NULL,
                        address TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        defaultCreditDays INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS event_stock_allocations (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        subEventId TEXT,
                        inventoryItemId TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        totalRequiredQty INTEGER NOT NULL,
                        ownAllocatedQty INTEGER NOT NULL,
                        rentedQty INTEGER NOT NULL,
                        vendorId TEXT,
                        vendorName TEXT NOT NULL,
                        dispatchDate INTEGER NOT NULL,
                        eventDate INTEGER NOT NULL,
                        returnDate INTEGER NOT NULL,
                        cleaningBufferDays INTEGER NOT NULL,
                        agreedVendorRate INTEGER NOT NULL,
                        pricingBasis TEXT NOT NULL,
                        returnDeadline INTEGER NOT NULL,
                        status TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS challans (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        challanNumber TEXT NOT NULL,
                        challanType TEXT NOT NULL,
                        vendorId TEXT,
                        vendorName TEXT NOT NULL,
                        vehicleNumber TEXT NOT NULL,
                        driverPhone TEXT NOT NULL,
                        supervisorName TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        returnDeadline INTEGER,
                        status TEXT NOT NULL,
                        proofPhotoUri TEXT,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS challan_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        challanId TEXT NOT NULL,
                        allocationId TEXT,
                        inventoryItemId TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        expectedQty INTEGER NOT NULL,
                        goodQty INTEGER NOT NULL,
                        damagedQty INTEGER NOT NULL,
                        missingQty INTEGER NOT NULL,
                        preExistingDefectNote TEXT NOT NULL,
                        damagePhotoUri TEXT,
                        vendorPenaltyAmount INTEGER NOT NULL,
                        clientRecoveryAmount INTEGER NOT NULL,
                        settlementStatus TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS finance_sync_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        lodgingTotal INTEGER NOT NULL,
                        travelsTotal INTEGER NOT NULL,
                        printingVendorTotal INTEGER NOT NULL,
                        printingClientTotal INTEGER NOT NULL,
                        syncedAt INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS guests (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        guestName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        groupOrFamilyName TEXT NOT NULL,
                        sideTag TEXT NOT NULL,
                        isVip INTEGER NOT NULL,
                        isOutstation INTEGER NOT NULL,
                        dietTag TEXT NOT NULL,
                        specialNote TEXT NOT NULL,
                        arrivalDateTime INTEGER,
                        departureDateTime INTEGER,
                        trainOrFlightNo TEXT NOT NULL,
                        rsvpStatus TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS lodging_properties (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        hotelName TEXT NOT NULL,
                        address TEXT NOT NULL,
                        managerPhone TEXT NOT NULL,
                        checkInRuleTime TEXT NOT NULL,
                        checkOutRuleTime TEXT NOT NULL,
                        defaultRoomRate INTEGER NOT NULL,
                        extraMattressRate INTEGER NOT NULL,
                        vendorId TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS room_allocations (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        propertyId TEXT NOT NULL,
                        roomNumber TEXT NOT NULL,
                        floorTag TEXT NOT NULL,
                        sideZone TEXT NOT NULL,
                        assignedGuestNames TEXT NOT NULL,
                        guestCount INTEGER NOT NULL,
                        extraMattressCount INTEGER NOT NULL,
                        roomServiceExtrasCost INTEGER NOT NULL,
                        lateCheckoutPenalty INTEGER NOT NULL,
                        checkInStatus TEXT NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vehicle_bookings (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        vehicleType TEXT NOT NULL,
                        vehicleNumber TEXT NOT NULL,
                        driverName TEXT NOT NULL,
                        driverPhone TEXT NOT NULL,
                        vendorId TEXT,
                        baseFare INTEGER NOT NULL,
                        extraKmOrHrCharge INTEGER NOT NULL,
                        driverBhattaFood INTEGER NOT NULL,
                        nightHaltCharge INTEGER NOT NULL,
                        tollParkingCharge INTEGER NOT NULL,
                        floralDecorTimingNote TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trip_schedules (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        vehicleId TEXT NOT NULL,
                        tripTitle TEXT NOT NULL,
                        guestNames TEXT NOT NULL,
                        pickupLocation TEXT NOT NULL,
                        dropLocation TEXT NOT NULL,
                        scheduledTime INTEGER NOT NULL,
                        actualDepartureTime INTEGER,
                        actualArrivalTime INTEGER,
                        status TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS printing_orders (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        itemType TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        pricingMode TEXT NOT NULL,
                        widthFt REAL NOT NULL,
                        heightFt REAL NOT NULL,
                        quantity INTEGER NOT NULL,
                        materialSpec TEXT NOT NULL,
                        pressVendorId TEXT,
                        pressVendorName TEXT NOT NULL,
                        vendorUnitRate INTEGER NOT NULL,
                        clientUnitRate INTEGER NOT NULL,
                        designCharge INTEGER NOT NULL,
                        workflowStage TEXT NOT NULL,
                        proofPhotoUri TEXT,
                        proofApprovedAt INTEGER,
                        deliveryDeadline INTEGER,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS event_checklists (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        subEventId TEXT,
                        category TEXT NOT NULL,
                        title TEXT NOT NULL,
                        assignedPersonOrVendor TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        estimatedCost INTEGER NOT NULL,
                        dueDateTime INTEGER,
                        dependencyNote TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS client_quotations (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        quotationNumber TEXT NOT NULL,
                        invoiceNumber TEXT NOT NULL,
                        clientName TEXT NOT NULL,
                        clientPhone TEXT NOT NULL,
                        clientAddress TEXT NOT NULL,
                        basePackageAmount INTEGER NOT NULL,
                        extraPlateRate INTEGER NOT NULL,
                        discountAmount INTEGER NOT NULL,
                        gstEnabled INTEGER NOT NULL,
                        gstPercent REAL NOT NULL,
                        termsAndNotes TEXT NOT NULL,
                        status TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS payment_slabs (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        quotationId TEXT NOT NULL,
                        slabTitle TEXT NOT NULL,
                        percent REAL NOT NULL,
                        expectedAmount INTEGER NOT NULL,
                        dueDate TEXT NOT NULL,
                        isPaid INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ledger_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        partyType TEXT NOT NULL,
                        partyId TEXT NOT NULL,
                        partyName TEXT NOT NULL,
                        direction TEXT NOT NULL,
                        category TEXT NOT NULL,
                        amount INTEGER NOT NULL,
                        paymentMode TEXT NOT NULL,
                        referenceNote TEXT NOT NULL,
                        billPhotoUri TEXT,
                        approvalStatus TEXT NOT NULL,
                        loggedByRole TEXT NOT NULL,
                        loggedByName TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS petty_cash_wallets (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        supervisorId TEXT NOT NULL,
                        supervisorName TEXT NOT NULL,
                        amountHandedOver INTEGER NOT NULL,
                        timestamp INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS staff_attendance (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        staffName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        staffRole TEXT NOT NULL,
                        shiftDate TEXT NOT NULL,
                        dailyWage INTEGER NOT NULL,
                        overtimeAmount INTEGER NOT NULL,
                        advancePaid INTEGER NOT NULL,
                        isPresent INTEGER NOT NULL,
                        isSettled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS media_upload_queue (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        sha256Hash TEXT NOT NULL,
                        localPath TEXT NOT NULL,
                        entityType TEXT NOT NULL,
                        entityId TEXT NOT NULL,
                        compressedSizeBytes INTEGER NOT NULL,
                        mimeType TEXT NOT NULL,
                        uploadStatus TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Extend inventory_master cleanly with defaults
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN stockType TEXT NOT NULL DEFAULT 'RETURNABLE_ASSET'")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN purchaseCostPrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN clientSellingRate REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN lowStockThreshold INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN trackingMode TEXT NOT NULL DEFAULT 'BULK_QUANTITY'")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN totalEventsUsed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN cumulativeDispatchedQty INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN estimatedLifeEvents INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN totalRevenueEarned REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN lastAuditDate INTEGER")

                // Extend vendors cleanly with CRM fields
                db.execSQL("ALTER TABLE vendors ADD COLUMN isBackupVendor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vendors ADD COLUMN backupForCategory TEXT")
                db.execSQL("ALTER TABLE vendors ADD COLUMN reliabilityScore REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE vendors ADD COLUMN totalDealsCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vendors ADD COLUMN totalFaultsCount INTEGER NOT NULL DEFAULT 0")

                // New Group 7 tables
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_transactions (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        inventoryItemId TEXT NOT NULL,
                        transactionType TEXT NOT NULL,
                        quantityDelta INTEGER NOT NULL,
                        unitPrice REAL NOT NULL,
                        supplierName TEXT NOT NULL,
                        eventId TEXT,
                        note TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vendor_catalog_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        vendorId TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        unit TEXT NOT NULL,
                        currentRate REAL NOT NULL,
                        currentRateDate INTEGER NOT NULL,
                        previousRate REAL,
                        previousRateDate INTEGER,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vendor_price_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        vendorId TEXT NOT NULL,
                        catalogItemId TEXT NOT NULL,
                        itemName TEXT NOT NULL,
                        rate REAL NOT NULL,
                        effectiveDate INTEGER NOT NULL,
                        eventId TEXT,
                        source TEXT NOT NULL,
                        note TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vendor_incidents (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        vendorId TEXT NOT NULL,
                        eventId TEXT,
                        incidentType TEXT NOT NULL,
                        severity TEXT NOT NULL,
                        description TEXT NOT NULL,
                        photoUri TEXT,
                        incidentDate INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recipe_regions (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        regionName TEXT NOT NULL,
                        isDefault INTEGER NOT NULL,
                        isCustom INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS maintenance_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        inventoryItemId TEXT,
                        itemName TEXT NOT NULL,
                        category TEXT NOT NULL,
                        quantity INTEGER NOT NULL DEFAULT 1,
                        issueDescription TEXT NOT NULL,
                        serviceType TEXT NOT NULL,
                        workshopOrTechName TEXT NOT NULL,
                        workshopPhone TEXT NOT NULL,
                        sentDate INTEGER NOT NULL,
                        expectedReturnDate INTEGER,
                        completedDate INTEGER,
                        estimatedCost REAL NOT NULL DEFAULT 0.0,
                        actualCost REAL NOT NULL DEFAULT 0.0,
                        billPhotoUri TEXT,
                        status TEXT NOT NULL DEFAULT 'IN_SERVICE',
                        notes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vehicle_compliance (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        vehicleId TEXT,
                        vehicleNumber TEXT NOT NULL,
                        vehicleLabel TEXT NOT NULL,
                        documentType TEXT NOT NULL,
                        documentNumber TEXT NOT NULL,
                        expiryDate INTEGER NOT NULL,
                        reminderDaysBefore INTEGER NOT NULL DEFAULT 15,
                        renewalCost REAL NOT NULL DEFAULT 0.0,
                        notes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS client_profiles (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        clientName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        alternatePhone TEXT NOT NULL DEFAULT '',
                        email TEXT NOT NULL DEFAULT '',
                        address TEXT NOT NULL DEFAULT '',
                        preferencesNote TEXT NOT NULL DEFAULT '',
                        tags TEXT NOT NULL DEFAULT '',
                        totalEventsCount INTEGER NOT NULL DEFAULT 0,
                        totalBilledAmount REAL NOT NULL DEFAULT 0.0,
                        totalPaidAmount REAL NOT NULL DEFAULT 0.0,
                        lastEventDate INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS crew_members (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        role TEXT NOT NULL,
                        payType TEXT NOT NULL,
                        defaultRate REAL,
                        isActive INTEGER NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_crew_members_role ON crew_members(role)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_crew_members_isActive ON crew_members(isActive)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS crew_assignments (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        crewMemberId TEXT NOT NULL,
                        shiftDate TEXT NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        reportingLocation TEXT NOT NULL,
                        dutyRole TEXT NOT NULL,
                        isTeamLeader INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        agreedPay REAL,
                        advancePaid REAL NOT NULL,
                        notes TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_crew_assignments_eventId ON crew_assignments(eventId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_crew_assignments_crewMemberId_shiftDate ON crew_assignments(crewMemberId, shiftDate)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_crew_assignments_shiftDate ON crew_assignments(shiftDate)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS leads (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        clientName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        preferredDate TEXT,
                        guestCount INTEGER,
                        venue TEXT NOT NULL,
                        estimatedBudget REAL,
                        stage TEXT NOT NULL,
                        followUpDate TEXT,
                        source TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        convertedEventId TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_leads_stage ON leads(stage)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_leads_followUpDate ON leads(followUpDate)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS quote_packages (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        leadId TEXT NOT NULL,
                        tierName TEXT NOT NULL,
                        perPlateRate REAL,
                        totalPackageAmount REAL NOT NULL,
                        includedSummary TEXT NOT NULL,
                        isSelected INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_quote_packages_leadId ON quote_packages(leadId)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS document_signatures (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        refType TEXT NOT NULL,
                        refId TEXT NOT NULL,
                        signerRole TEXT NOT NULL,
                        signerName TEXT NOT NULL,
                        imagePath TEXT NOT NULL,
                        signedAt INTEGER NOT NULL,
                        notes TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_document_signatures_refType_refId ON document_signatures(refType, refId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS proof_photos (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        refType TEXT NOT NULL,
                        refId TEXT NOT NULL,
                        phase TEXT NOT NULL,
                        imagePath TEXT NOT NULL,
                        caption TEXT,
                        capturedBy TEXT NOT NULL,
                        capturedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_proof_photos_refType_refId ON proof_photos(refType, refId)")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE inventory_master ADD COLUMN qrCodeLabel TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_kits (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        isActive INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_kits_category ON stock_kits(category)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_kits_isActive ON stock_kits(isActive)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_kit_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        kitId TEXT NOT NULL,
                        stockItemId TEXT NOT NULL,
                        defaultQty REAL NOT NULL,
                        notes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_kit_items_kitId ON stock_kit_items(kitId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_kit_items_stockItemId ON stock_kit_items(stockItemId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS event_linked_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        stockItemId TEXT NOT NULL,
                        ratioPerGuest REAL NOT NULL,
                        roundUpMode TEXT NOT NULL DEFAULT 'CEIL',
                        isAutoScaled INTEGER NOT NULL DEFAULT 1,
                        manualOverrideQty REAL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_event_linked_items_eventId ON event_linked_items(eventId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_event_linked_items_stockItemId ON event_linked_items(stockItemId)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sub_events (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        parentEventId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        eventDate TEXT NOT NULL,
                        startTime TEXT NOT NULL,
                        endTime TEXT NOT NULL,
                        venueHall TEXT NOT NULL DEFAULT '',
                        guestCount INTEGER,
                        packageAmount REAL,
                        notes TEXT NOT NULL DEFAULT '',
                        sortOrder INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sub_events_parentEventId ON sub_events(parentEventId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sub_events_eventDate ON sub_events(eventDate)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS timeline_cues (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        subEventId TEXT,
                        title TEXT NOT NULL,
                        startTimeMinutes INTEGER NOT NULL,
                        durationMinutes INTEGER NOT NULL DEFAULT 30,
                        assignedVendorOrRole TEXT NOT NULL DEFAULT 'Venue',
                        locationNote TEXT,
                        status TEXT NOT NULL DEFAULT 'Pending',
                        autoShiftEnabled INTEGER NOT NULL DEFAULT 1,
                        sortOrder INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_timeline_cues_eventId ON timeline_cues(eventId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_timeline_cues_subEventId ON timeline_cues(subEventId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_timeline_cues_sortOrder ON timeline_cues(sortOrder)")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS fuel_trip_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT,
                        assetName TEXT NOT NULL,
                        logType TEXT NOT NULL,
                        logDate TEXT NOT NULL,
                        fuelUnit TEXT NOT NULL DEFAULT 'ltr',
                        fuelIssued REAL NOT NULL DEFAULT 0.0,
                        fuelReturned REAL NOT NULL DEFAULT 0.0,
                        meterStart REAL,
                        meterEnd REAL,
                        fuelRatePerUnit REAL,
                        operatorName TEXT,
                        notes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_fuel_trip_logs_eventId ON fuel_trip_logs(eventId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_fuel_trip_logs_logDate ON fuel_trip_logs(logDate)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_fuel_trip_logs_logType ON fuel_trip_logs(logType)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS guest_passes (
                        id TEXT NOT NULL PRIMARY KEY,
                        workspaceId TEXT NOT NULL,
                        ownerBusinessId TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        updatedBy TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL,
                        eventId TEXT NOT NULL,
                        guestName TEXT NOT NULL,
                        phone TEXT,
                        passTier TEXT NOT NULL DEFAULT 'Guest',
                        tableOrZone TEXT,
                        qrCodeToken TEXT NOT NULL,
                        isCheckedIn INTEGER NOT NULL DEFAULT 0,
                        checkedInAt INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_guest_passes_eventId ON guest_passes(eventId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_guest_passes_qrCodeToken ON guest_passes(qrCodeToken)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "eventdesk_pro_local.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
