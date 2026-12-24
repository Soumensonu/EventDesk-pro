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
            notes = "Ivory molded stackable chairs"
        ),
        InventoryMasterEntity(
            id = "inv_banquet_table", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Round Banquet Tables (5ft)", category = StockCategory.FURNITURE.name, ownershipMode = OwnershipMode.HYBRID.name,
            totalOwnQty = 35, underRepairQty = 2, writtenOffQty = 0,
            defaultRentalRate = 160L, vendorPenaltyRate = 650L, clientRecoveryRate = 900L, unit = "pcs",
            notes = "Folding plywood top"
        ),
        InventoryMasterEntity(
            id = "inv_par_light", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Warm LED Par Lights", category = StockCategory.LIGHTING_SOUND.name, ownershipMode = OwnershipMode.HYBRID.name,
            totalOwnQty = 24, underRepairQty = 2, writtenOffQty = 0,
            defaultRentalRate = 180L, vendorPenaltyRate = 1400L, clientRecoveryRate = 1900L, unit = "pcs",
            notes = "DMX 18x12W RGBW"
        ),
        InventoryMasterEntity(
            id = "inv_led_wall", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "LED Wall Panels (P2.6)", category = StockCategory.LIGHTING_SOUND.name, ownershipMode = OwnershipMode.RENT_ONLY.name,
            totalOwnQty = 0, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 450L, vendorPenaltyRate = 6500L, clientRecoveryRate = 8000L, unit = "sqft",
            notes = "Always sourced from AV partner"
        ),
        InventoryMasterEntity(
            id = "inv_bone_china", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Bone China Dinner Plates", category = StockCategory.CROCKERY_UTENSILS.name, ownershipMode = OwnershipMode.OWN_ONLY.name,
            totalOwnQty = 450, underRepairQty = 10, writtenOffQty = 5,
            defaultRentalRate = 25L, vendorPenaltyRate = 160L, clientRecoveryRate = 220L, unit = "pcs",
            notes = "Gold rimmed royal set"
        ),
        InventoryMasterEntity(
            id = "inv_chafing_dish", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Brass Chafing Dishes (8L)", category = StockCategory.CROCKERY_UTENSILS.name, ownershipMode = OwnershipMode.OWN_ONLY.name,
            totalOwnQty = 40, underRepairQty = 2, writtenOffQty = 0,
            defaultRentalRate = 320L, vendorPenaltyRate = 2200L, clientRecoveryRate = 3000L, unit = "set",
            notes = "Roll-top copper base"
        ),
        InventoryMasterEntity(
            id = "inv_generator", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "62kVA Silent DG Generator", category = StockCategory.GENERATOR_POWER.name, ownershipMode = OwnershipMode.RENT_ONLY.name,
            totalOwnQty = 0, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 9500L, vendorPenaltyRate = 0L, clientRecoveryRate = 0L, unit = "set",
            notes = "Includes operator & changeover"
        ),
        InventoryMasterEntity(
            id = "inv_marquee_truss", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            itemName = "Aluminium Box Truss", category = StockCategory.TENT_PANDAL.name, ownershipMode = OwnershipMode.HYBRID.name,
            totalOwnQty = 120, underRepairQty = 0, writtenOffQty = 0,
            defaultRentalRate = 90L, vendorPenaltyRate = 1500L, clientRecoveryRate = 2000L, unit = "ft",
            notes = "Heavy-duty lighting arch"
        )
    )

    fun starterVendors(now: Long = System.currentTimeMillis()): List<VendorEntity> = listOf(
        VendorEntity(
            id = "ven_shree_tent", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Shree Ganesh Tent & Furniture", phone = "+91 98220 11223", category = StockCategory.FURNITURE.name,
            address = "MIDC Godown Rd, Pune", notes = "Bulk fiber chairs & German hangars", defaultCreditDays = 15
        ),
        VendorEntity(
            id = "ven_apex_av", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Apex Sound & LED Pro", phone = "+91 98451 99001", category = StockCategory.LIGHTING_SOUND.name,
            address = "Indiranagar, Bengaluru", notes = "P2.6 curved LED walls & DMX par rigs", defaultCreditDays = 10
        ),
        VendorEntity(
            id = "ven_power_dg", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Bharat Silent Generators", phone = "+91 98301 55442", category = StockCategory.GENERATOR_POWER.name,
            address = "Park Circus, Kolkata", notes = "62kVA & 125kVA acoustic DG sets", defaultCreditDays = 7
        ),
        VendorEntity(
            id = "ven_floral_arts", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Mahalaxmi Floral & Decor", phone = "+91 98112 77321", category = StockCategory.DECOR_FLORALS.name,
            address = "Market Yard, Pune", notes = "Brass props & imported orchids", defaultCreditDays = 7
        ),
        VendorEntity(
            id = "ven_royal_crockery", workspaceId = WS, ownerBusinessId = BIZ, updatedAt = now, updatedBy = BIZ,
            syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            vendorName = "Royal Banquet Crockery", phone = "+91 98765 44109", category = StockCategory.CROCKERY_UTENSILS.name,
            address = "Banjara Hills, Hyderabad", notes = "Buffet risers & bone china backup", defaultCreditDays = 14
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
}
