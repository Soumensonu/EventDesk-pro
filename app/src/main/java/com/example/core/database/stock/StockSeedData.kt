package com.example.core.database.stock

import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.stock.domain.AllocationStatus
import com.example.feature.stock.domain.ChallanStatus
import com.example.feature.stock.domain.ChallanType
import com.example.feature.stock.domain.OwnershipMode
import com.example.feature.stock.domain.PricingBasis
import com.example.feature.stock.domain.SettlementStatus
import com.example.feature.stock.domain.StockCategory

object StockSeedData {
    private const val WS = SeedData.OWNER_WORKSPACE_ID
    private const val BIZ = SeedData.OWNER_BUSINESS_ID
    private const val DAY = 24L * 60L * 60L * 1000L
    private const val HOUR = 60L * 60L * 1000L

    fun starterInventory(now: Long = System.currentTimeMillis()): List<InventoryMasterEntity> = listOf(
        InventoryMasterEntity(
            id = "inv_fiber_chair", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Fiber Banquet Chairs", category = StockCategory.FURNITURE.name, ownershipMode = OwnershipMode.HYBRID.name,
            totalOwnQty = 200, underRepairQty = 8, writtenOffQty = 2,
            defaultRentalRate = 35L, vendorPenaltyRate = 180L, clientRecoveryRate = 260L, unit = "pcs",
            notes = "Ivory molded stackable chairs",
            stockType = "RETURNABLE_ASSET", purchaseCostPrice = 420.0, trackingMode = "BULK_QUANTITY",
            totalEventsUsed = 18, cumulativeDispatchedQty = 2850, estimatedLifeEvents = 120, totalRevenueEarned = 99750.0,
            lastAuditDate = now - 14 * DAY
        ),
        InventoryMasterEntity(
            id = "inv_banquet_table", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Round Banquet Tables (5ft)", category = StockCategory.FURNITURE.name, ownershipMode = OwnershipMode.HYBRID.name,
            totalOwnQty = 35, underRepairQty = 2, writtenOffQty = 0,
            defaultRentalRate = 160L, vendorPenaltyRate = 650L, clientRecoveryRate = 900L, unit = "pcs",
            notes = "Folding plywood top",
            stockType = "RETURNABLE_ASSET", purchaseCostPrice = 2400.0, trackingMode = "BULK_QUANTITY",
            totalEventsUsed = 14, cumulativeDispatchedQty = 410, estimatedLifeEvents = 100, totalRevenueEarned = 65600.0,
            lastAuditDate = now - 20 * DAY
        ),
        InventoryMasterEntity(
            id = "inv_par_light", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Warm LED Par Lights", category = StockCategory.LIGHTING_SOUND.name, ownershipMode = OwnershipMode.HYBRID.name,
            totalOwnQty = 24, underRepairQty = 2, writtenOffQty = 0,
            defaultRentalRate = 180L, vendorPenaltyRate = 1400L, clientRecoveryRate = 1900L, unit = "pcs",
            notes = "DMX 18x12W RGBW",
            stockType = "RETURNABLE_ASSET", purchaseCostPrice = 2800.0, trackingMode = "BULK_QUANTITY",
            totalEventsUsed = 22, cumulativeDispatchedQty = 520, estimatedLifeEvents = 80, totalRevenueEarned = 93600.0
        ),
        InventoryMasterEntity(
            id = "inv_led_wall", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "LED Wall Panels (P2.6)", category = StockCategory.LIGHTING_SOUND.name, ownershipMode = OwnershipMode.RENT_ONLY.name,
            totalOwnQty = 0, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 450L, vendorPenaltyRate = 6500L, clientRecoveryRate = 8000L, unit = "sqft",
            notes = "Always sourced from AV partner",
            stockType = "RETURNABLE_ASSET", trackingMode = "BULK_QUANTITY", totalEventsUsed = 9, cumulativeDispatchedQty = 1440
        ),
        InventoryMasterEntity(
            id = "inv_bone_china", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Bone China Dinner Plates", category = StockCategory.CROCKERY_UTENSILS.name, ownershipMode = OwnershipMode.OWN_ONLY.name,
            totalOwnQty = 450, underRepairQty = 10, writtenOffQty = 5,
            defaultRentalRate = 25L, vendorPenaltyRate = 160L, clientRecoveryRate = 220L, unit = "pcs",
            notes = "Gold rimmed royal set",
            stockType = "RETURNABLE_ASSET", purchaseCostPrice = 260.0, trackingMode = "BULK_QUANTITY",
            totalEventsUsed = 26, cumulativeDispatchedQty = 8900, estimatedLifeEvents = 150, totalRevenueEarned = 222500.0
        ),
        InventoryMasterEntity(
            id = "inv_chafing_dish", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Brass Chafing Dishes (8L)", category = StockCategory.CROCKERY_UTENSILS.name, ownershipMode = OwnershipMode.OWN_ONLY.name,
            totalOwnQty = 40, underRepairQty = 2, writtenOffQty = 0,
            defaultRentalRate = 320L, vendorPenaltyRate = 2200L, clientRecoveryRate = 3000L, unit = "set",
            notes = "Roll-top copper base",
            stockType = "RETURNABLE_ASSET", purchaseCostPrice = 4200.0, trackingMode = "BULK_QUANTITY",
            totalEventsUsed = 19, cumulativeDispatchedQty = 680, estimatedLifeEvents = 100, totalRevenueEarned = 217600.0
        ),
        InventoryMasterEntity(
            id = "inv_generator", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "62kVA Silent DG Generator", category = StockCategory.GENERATOR_POWER.name, ownershipMode = OwnershipMode.RENT_ONLY.name,
            totalOwnQty = 0, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 9500L, vendorPenaltyRate = 0L, clientRecoveryRate = 0L, unit = "set",
            notes = "Includes operator & changeover",
            stockType = "RETURNABLE_ASSET", purchaseCostPrice = 0.0, trackingMode = "SINGLE_ASSET",
            totalEventsUsed = 11, cumulativeDispatchedQty = 11, estimatedLifeEvents = 200, totalRevenueEarned = 104500.0
        ),
        InventoryMasterEntity(
            id = "inv_marquee_truss", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Aluminium Box Truss", category = StockCategory.TENT_PANDAL.name, ownershipMode = OwnershipMode.HYBRID.name,
            totalOwnQty = 120, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 90L, vendorPenaltyRate = 1500L, clientRecoveryRate = 2000L, unit = "ft",
            notes = "Heavy-duty lighting arch",
            stockType = "RETURNABLE_ASSET", purchaseCostPrice = 1150.0, trackingMode = "BULK_QUANTITY",
            totalEventsUsed = 16, cumulativeDispatchedQty = 1620, estimatedLifeEvents = 180, totalRevenueEarned = 145800.0
        ),
        // One-Time Consumables
        InventoryMasterEntity(
            id = "inv_cons_fuel_gel", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Chafing Fuel Gel Cans (2hr)", category = StockCategory.CROCKERY_UTENSILS.name, ownershipMode = OwnershipMode.OWN_ONLY.name,
            totalOwnQty = 42, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 0L, vendorPenaltyRate = 0L, clientRecoveryRate = 0L, unit = "pcs",
            notes = "Smokeless methanol gel cans",
            stockType = "ONE_TIME_CONSUMABLE", purchaseCostPrice = 28.0, clientSellingRate = 55.0,
            lowStockThreshold = 50, trackingMode = "BULK_QUANTITY", totalEventsUsed = 12, cumulativeDispatchedQty = 420,
            totalRevenueEarned = 23100.0
        ),
        InventoryMasterEntity(
            id = "inv_cons_napkin", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Gold Foil Paper Napkins (100s)", category = StockCategory.CROCKERY_UTENSILS.name, ownershipMode = OwnershipMode.OWN_ONLY.name,
            totalOwnQty = 18, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 0L, vendorPenaltyRate = 0L, clientRecoveryRate = 0L, unit = "pkt",
            notes = "2-ply wedding banquet pack",
            stockType = "ONE_TIME_CONSUMABLE", purchaseCostPrice = 65.0, clientSellingRate = 110.0,
            lowStockThreshold = 25, trackingMode = "BULK_QUANTITY", totalEventsUsed = 15, cumulativeDispatchedQty = 190,
            totalRevenueEarned = 20900.0
        ),
        InventoryMasterEntity(
            id = "inv_cons_carpet_tape", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Double-Sided Carpet Tape (50m)", category = StockCategory.TENT_PANDAL.name, ownershipMode = OwnershipMode.OWN_ONLY.name,
            totalOwnQty = 32, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 0L, vendorPenaltyRate = 0L, clientRecoveryRate = 0L, unit = "roll",
            notes = "Stage & aisle carpet bonding",
            stockType = "ONE_TIME_CONSUMABLE", purchaseCostPrice = 140.0, clientSellingRate = 220.0,
            lowStockThreshold = 15, trackingMode = "BULK_QUANTITY", totalEventsUsed = 9, cumulativeDispatchedQty = 64,
            totalRevenueEarned = 14080.0
        )
    )

    fun starterVendors(now: Long = System.currentTimeMillis()): List<VendorEntity> = listOf(
        VendorEntity(
            id = "ven_shree_tent", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Shree Ganesh Tent & Furniture", phone = "+91 98220 11223", category = StockCategory.FURNITURE.name,
            address = "MIDC Godown Rd, Pune", notes = "Bulk fiber chairs & German hangars", defaultCreditDays = 15,
            isBackupVendor = false, reliabilityScore = 4.8, totalDealsCount = 18, totalFaultsCount = 1
        ),
        VendorEntity(
            id = "ven_apex_av", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Apex Sound & LED Pro", phone = "+91 98451 99001", category = StockCategory.LIGHTING_SOUND.name,
            address = "Indiranagar, Bengaluru", notes = "P2.6 curved LED walls & DMX par rigs", defaultCreditDays = 10,
            isBackupVendor = false, reliabilityScore = 4.3, totalDealsCount = 14, totalFaultsCount = 2
        ),
        VendorEntity(
            id = "ven_power_dg", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Bharat Silent Generators", phone = "+91 98301 55442", category = StockCategory.GENERATOR_POWER.name,
            address = "Park Circus, Kolkata", notes = "62kVA & 125kVA acoustic DG sets", defaultCreditDays = 7,
            isBackupVendor = false, reliabilityScore = 5.0, totalDealsCount = 11, totalFaultsCount = 0
        ),
        VendorEntity(
            id = "ven_floral_arts", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Mahalaxmi Floral & Decor", phone = "+91 98112 77321", category = StockCategory.DECOR_FLORALS.name,
            address = "Market Yard, Pune", notes = "Brass props & imported orchids", defaultCreditDays = 7,
            isBackupVendor = true, backupForCategory = "Floral & Decor", reliabilityScore = 4.5, totalDealsCount = 7, totalFaultsCount = 1
        ),
        VendorEntity(
            id = "ven_royal_crockery", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Royal Banquet Crockery", phone = "+91 98765 44109", category = StockCategory.CROCKERY_UTENSILS.name,
            address = "Banjara Hills, Hyderabad", notes = "Buffet risers & bone china backup", defaultCreditDays = 14,
            isBackupVendor = true, backupForCategory = "Catering & Crockery", reliabilityScore = 5.0, totalDealsCount = 9, totalFaultsCount = 0
        )
    )

    fun starterVendorCatalog(now: Long = System.currentTimeMillis()): List<VendorCatalogItemEntity> = listOf(
        VendorCatalogItemEntity(
            id = "vc_shree_chair", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_shree_tent", itemName = "Fiber Banquet Chairs", unit = "pcs",
            currentRate = 32.0, currentRateDate = now - 5 * DAY,
            previousRate = 28.0, previousRateDate = now - 45 * DAY,
            notes = "Wedding peak season rate"
        ),
        VendorCatalogItemEntity(
            id = "vc_shree_table", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_shree_tent", itemName = "Round Banquet Tables (5ft)", unit = "pcs",
            currentRate = 145.0, currentRateDate = now - 10 * DAY,
            previousRate = 155.0, previousRateDate = now - 60 * DAY,
            notes = "Discounted for bulk booking"
        ),
        VendorCatalogItemEntity(
            id = "vc_apex_par", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_apex_av", itemName = "Warm LED Par Lights", unit = "pcs",
            currentRate = 175.0, currentRateDate = now - 4 * DAY,
            previousRate = 160.0, previousRateDate = now - 50 * DAY,
            notes = "Includes DMX cabling"
        ),
        VendorCatalogItemEntity(
            id = "vc_apex_led", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_apex_av", itemName = "LED Wall Panels (P2.6)", unit = "sqft",
            currentRate = 420.0, currentRateDate = now - 12 * DAY,
            previousRate = 420.0, previousRateDate = now - 90 * DAY,
            notes = "Standard indoor curved panel"
        ),
        VendorCatalogItemEntity(
            id = "vc_dg_62kva", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_power_dg", itemName = "62kVA Silent DG Generator", unit = "set",
            currentRate = 9500.0, currentRateDate = now - 8 * DAY,
            previousRate = 9000.0, previousRateDate = now - 75 * DAY,
            notes = "8-hour shift + operator"
        )
    )

    fun starterPriceHistory(now: Long = System.currentTimeMillis()): List<VendorPriceHistoryEntity> = listOf(
        VendorPriceHistoryEntity(
            id = "vph_1", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_shree_tent", catalogItemId = "vc_shree_chair", itemName = "Fiber Banquet Chairs",
            rate = 28.0, effectiveDate = now - 45 * DAY, eventId = null, source = "MANUAL_UPDATE", note = "Off-season quote"
        ),
        VendorPriceHistoryEntity(
            id = "vph_2", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_shree_tent", catalogItemId = "vc_shree_chair", itemName = "Fiber Banquet Chairs",
            rate = 32.0, effectiveDate = now - 5 * DAY, eventId = SeedData.EVENT_WEDDING_ID, source = "EVENT_CHALLAN", note = "Peak December rate"
        ),
        VendorPriceHistoryEntity(
            id = "vph_3", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_apex_av", catalogItemId = "vc_apex_par", itemName = "Warm LED Par Lights",
            rate = 160.0, effectiveDate = now - 50 * DAY, eventId = null, source = "MANUAL_UPDATE", note = "Opening season rate"
        ),
        VendorPriceHistoryEntity(
            id = "vph_4", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_apex_av", catalogItemId = "vc_apex_par", itemName = "Warm LED Par Lights",
            rate = 175.0, effectiveDate = now - 4 * DAY, eventId = SeedData.EVENT_WEDDING_ID, source = "EVENT_CHALLAN", note = "Added truss clamps"
        )
    )

    fun starterIncidents(now: Long = System.currentTimeMillis()): List<VendorIncidentEntity> = listOf(
        VendorIncidentEntity(
            id = "vinc_1", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_apex_av", eventId = SeedData.EVENT_WEDDING_ID,
            incidentType = "DAMAGED_ITEM", severity = "MEDIUM",
            description = "2 par light clamps arrived slightly bent during gate check",
            photoUri = null, incidentDate = now - 2 * DAY
        ),
        VendorIncidentEntity(
            id = "vinc_2", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorId = "ven_shree_tent", eventId = null,
            incidentType = "LATE_DELIVERY", severity = "LOW",
            description = "Truck reached venue 40 minutes after scheduled slot",
            photoUri = null, incidentDate = now - 16 * DAY
        )
    )

    fun starterAllocations(now: Long = System.currentTimeMillis()): List<EventStockAllocationEntity> = listOf(
        // Wedding Allocation 1: Auto-split 180 Own + 120 Rented chairs
        EventStockAllocationEntity(
            id = "alloc_w_chair", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, subEventId = "sub_w4",
            inventoryItemId = "inv_fiber_chair", itemName = "Fiber Banquet Chairs",
            totalRequiredQty = 300, ownAllocatedQty = 180, rentedQty = 120,
            vendorId = "ven_shree_tent", vendorName = "Shree Ganesh Tent & Furniture",
            dispatchDate = now - DAY, eventDate = now, returnDate = now + DAY,
            cleaningBufferDays = 1, agreedVendorRate = 32L, pricingBasis = PricingBasis.PER_DAY.name,
            returnDeadline = now + 4 * HOUR, // Within 6 hours -> triggers Urgent Return Deadline alert!
            status = AllocationStatus.DISPATCHED.name
        ),
        // Wedding Allocation 2: Par lights with Partial Return pending
        EventStockAllocationEntity(
            id = "alloc_w_par", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, subEventId = "sub_w2",
            inventoryItemId = "inv_par_light", itemName = "Warm LED Par Lights",
            totalRequiredQty = 50, ownAllocatedQty = 20, rentedQty = 30,
            vendorId = "ven_apex_av", vendorName = "Apex Sound & LED Pro",
            dispatchDate = now - DAY, eventDate = now, returnDate = now + DAY,
            cleaningBufferDays = 1, agreedVendorRate = 175L, pricingBasis = PricingBasis.PER_EVENT.name,
            returnDeadline = now - 2 * HOUR, // Overdue -> Urgent Return Deadline!
            status = AllocationStatus.PARTIAL_RETURN.name
        ),
        // Wedding Allocation 3: 62kVA Generator (Rent only)
        EventStockAllocationEntity(
            id = "alloc_w_dg", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, subEventId = null,
            inventoryItemId = "inv_generator", itemName = "62kVA Silent DG Generator",
            totalRequiredQty = 1, ownAllocatedQty = 0, rentedQty = 1,
            vendorId = "ven_power_dg", vendorName = "Bharat Silent Generators",
            dispatchDate = now - DAY, eventDate = now, returnDate = now + 2 * DAY,
            cleaningBufferDays = 0, agreedVendorRate = 9500L, pricingBasis = PricingBasis.PER_DAY.name,
            returnDeadline = now + 48 * HOUR,
            status = AllocationStatus.DISPATCHED.name
        ),
        // Corporate Allocation overlapping Wedding window -> creates live Double-Booking Clash Radar demo!
        EventStockAllocationEntity(
            id = "alloc_c_chair", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, subEventId = "sub_c1",
            inventoryItemId = "inv_fiber_chair", itemName = "Fiber Banquet Chairs",
            totalRequiredQty = 100, ownAllocatedQty = 80, rentedQty = 20,
            vendorId = "ven_shree_tent", vendorName = "Shree Ganesh Tent & Furniture",
            dispatchDate = now, eventDate = now + DAY, returnDate = now + 2 * DAY,
            cleaningBufferDays = 1, agreedVendorRate = 35L, pricingBasis = PricingBasis.PER_DAY.name,
            returnDeadline = now + 72 * HOUR,
            status = AllocationStatus.PLANNED.name
        ),
        // Corporate LED wall
        EventStockAllocationEntity(
            id = "alloc_c_led", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, subEventId = "sub_c1",
            inventoryItemId = "inv_led_wall", itemName = "LED Wall Panels (P2.6)",
            totalRequiredQty = 180, ownAllocatedQty = 0, rentedQty = 180,
            vendorId = "ven_apex_av", vendorName = "Apex Sound & LED Pro",
            dispatchDate = now + 10 * DAY, eventDate = now + 11 * DAY, returnDate = now + 12 * DAY,
            cleaningBufferDays = 1, agreedVendorRate = 420L, pricingBasis = PricingBasis.PER_EVENT.name,
            returnDeadline = now + 12 * DAY,
            status = AllocationStatus.PLANNED.name
        )
    )

    fun starterChallans(now: Long = System.currentTimeMillis()): Pair<List<ChallanEntity>, List<ChallanItemEntity>> {
        val challans = listOf(
            ChallanEntity(
                id = "ch_001", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now - 6 * HOUR, updatedBy = "EDP-4829-STF02",
                syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                eventId = SeedData.EVENT_WEDDING_ID, challanNumber = "CH-2026-001",
                challanType = ChallanType.VENDOR_IN.name,
                vendorId = "ven_apex_av", vendorName = "Apex Sound & LED Pro",
                vehicleNumber = "MH-12-PQ-4490", driverPhone = "+91 98233 00112",
                supervisorName = "Kavita Verma", timestamp = now - 6 * HOUR,
                returnDeadline = now - 2 * HOUR, status = ChallanStatus.PARTIAL_RETURN.name,
                proofPhotoUri = null, notes = "2 par light clamps slightly bent on arrival"
            ),
            ChallanEntity(
                id = "ch_002", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now - 10 * HOUR, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                eventId = SeedData.EVENT_WEDDING_ID, challanNumber = "CH-2026-002",
                challanType = ChallanType.OWN_DISPATCH.name,
                vendorId = null, vendorName = "Own Godown",
                vehicleNumber = "MH-14-GH-8821", driverPhone = "+91 98111 45209",
                supervisorName = "Kavita Verma", timestamp = now - 10 * HOUR,
                returnDeadline = now + 24 * HOUR, status = ChallanStatus.OPEN.name,
                proofPhotoUri = null, notes = "Reception lawn seating & buffet dispatch"
            )
        )
        val items = listOf(
            ChallanItemEntity(
                id = "chi_001", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now - 6 * HOUR, updatedBy = "EDP-4829-STF02",
                syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                challanId = "ch_001", allocationId = "alloc_w_par",
                inventoryItemId = "inv_par_light", itemName = "Warm LED Par Lights",
                expectedQty = 30, goodQty = 25, damagedQty = 2, missingQty = 3,
                preExistingDefectNote = "2 clamps bent at gate check",
                damagePhotoUri = null, vendorPenaltyAmount = 2800L, clientRecoveryAmount = 3800L,
                settlementStatus = SettlementStatus.PENDING.name
            ),
            ChallanItemEntity(
                id = "chi_002", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now - 10 * HOUR, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                challanId = "ch_002", allocationId = "alloc_w_chair",
                inventoryItemId = "inv_fiber_chair", itemName = "Fiber Banquet Chairs",
                expectedQty = 180, goodQty = 180, damagedQty = 0, missingQty = 0,
                preExistingDefectNote = "",
                damagePhotoUri = null, vendorPenaltyAmount = 0L, clientRecoveryAmount = 0L,
                settlementStatus = SettlementStatus.PENDING.name
            )
        )
        return challans to items
    }

    fun starterKits(now: Long = System.currentTimeMillis()): Pair<List<StockKitEntity>, List<StockKitItemEntity>> {
        val kits = listOf(
            StockKitEntity(
                id = "kit_buffet_setup",
                workspaceId = WS,
                ownerBusinessId = BIZ,
                updatedAt = now,
                updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                name = "Buffet Setup Kit",
                category = StockCategory.CROCKERY_UTENSILS.name,
                description = "Standard 100-guest royal buffet counter bundle with warmers, plates & fuel cans",
                isActive = true
            ),
            StockKitEntity(
                id = "kit_dj_light",
                workspaceId = WS,
                ownerBusinessId = BIZ,
                updatedAt = now,
                updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                name = "DJ & Stage Light Kit",
                category = StockCategory.LIGHTING_SOUND.name,
                description = "Compact stage lighting arch rig with par cans, truss & carpet bonding tape",
                isActive = true
            )
        )
        val items = listOf(
            StockKitItemEntity(
                id = "ki_buf_1", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                kitId = "kit_buffet_setup", stockItemId = "inv_chafing_dish", defaultQty = 6.0, notes = "Main course warmers"
            ),
            StockKitItemEntity(
                id = "ki_buf_2", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                kitId = "kit_buffet_setup", stockItemId = "inv_bone_china", defaultQty = 120.0, notes = "20% buffer included"
            ),
            StockKitItemEntity(
                id = "ki_buf_3", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                kitId = "kit_buffet_setup", stockItemId = "inv_cons_fuel_gel", defaultQty = 12.0, notes = "2 cans per chafing dish"
            ),
            StockKitItemEntity(
                id = "ki_buf_4", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                kitId = "kit_buffet_setup", stockItemId = "inv_cons_napkin", defaultQty = 4.0, notes = "Counter dispenser packs"
            ),
            StockKitItemEntity(
                id = "ki_dj_1", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                kitId = "kit_dj_light", stockItemId = "inv_par_light", defaultQty = 12.0, notes = "Warm RGBW stage wash"
            ),
            StockKitItemEntity(
                id = "ki_dj_2", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                kitId = "kit_dj_light", stockItemId = "inv_marquee_truss", defaultQty = 40.0, notes = "Goalpost lighting arch"
            ),
            StockKitItemEntity(
                id = "ki_dj_3", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
                syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
                kitId = "kit_dj_light", stockItemId = "inv_cons_carpet_tape", defaultQty = 2.0, notes = "Cable & edge bonding"
            )
        )
        return kits to items
    }
}
