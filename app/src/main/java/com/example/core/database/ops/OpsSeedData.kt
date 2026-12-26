package com.example.core.database.ops

import com.example.core.db.SeedData
import com.example.core.types.SyncStatus

object OpsSeedData {
    private const val DAY_MS = 86_400_000L

    fun starterMaintenance(now: Long = System.currentTimeMillis()): List<MaintenanceRecordEntity> = listOf(
        MaintenanceRecordEntity(
            id = "mnt_dg_service",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            inventoryItemId = null,
            itemName = "Silent Generator 62.5 KVA",
            category = "GENERATOR",
            quantity = 1,
            issueDescription = "Scheduled 500-hr engine oil & diesel filter service",
            serviceType = "REGULAR_SERVICE",
            workshopOrTechName = "Kolkata PowerCare Engineers",
            workshopPhone = "+919830144210",
            sentDate = now - 2 * DAY_MS,
            expectedReturnDate = now + 2 * DAY_MS,
            completedDate = null,
            estimatedCost = 6500.0,
            actualCost = 0.0,
            billPhotoUri = null,
            status = "IN_SERVICE",
            notes = "Check radiator coolant level before dispatch"
        ),
        MaintenanceRecordEntity(
            id = "mnt_chafing_weld",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now - 5 * DAY_MS,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            inventoryItemId = null,
            itemName = "Brass Chafing Dish Stand (Set of 6)",
            category = "CATERING_EQUIPMENT",
            quantity = 6,
            issueDescription = "Lid hinge welding & polish",
            serviceType = "WELDING",
            workshopOrTechName = "Maity Steel Works",
            workshopPhone = "+919831188741",
            sentDate = now - 8 * DAY_MS,
            expectedReturnDate = now - 5 * DAY_MS,
            completedDate = now - 5 * DAY_MS,
            estimatedCost = 2200.0,
            actualCost = 2400.0,
            billPhotoUri = null,
            status = "COMPLETED",
            notes = "All 6 stands tested & returned to godown"
        )
    )

    fun starterVehicleCompliance(now: Long = System.currentTimeMillis()): List<VehicleComplianceEntity> = listOf(
        VehicleComplianceEntity(
            id = "vc_pickup_ins",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            vehicleId = null,
            vehicleNumber = "WB-06-J-4412",
            vehicleLabel = "Tata 407 Decor Pickup",
            documentType = "INSURANCE",
            documentNumber = "NIC-2025-883412",
            expiryDate = now + 7 * DAY_MS, // Expiring soon (amber alert)
            reminderDaysBefore = 15,
            renewalCost = 18500.0,
            notes = "Comprehensive commercial cover"
        ),
        VehicleComplianceEntity(
            id = "vc_bolero_puc",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            vehicleId = null,
            vehicleNumber = "WB-02-AK-9015",
            vehicleLabel = "Mahindra Bolero Pickup",
            documentType = "PUC",
            documentNumber = "PUC-WB-99214",
            expiryDate = now - 2 * DAY_MS, // Expired (crimson alert)
            reminderDaysBefore = 15,
            renewalCost = 350.0,
            notes = "Renew immediately before next event trip"
        ),
        VehicleComplianceEntity(
            id = "vc_pickup_fitness",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = SeedData.OWNER_BUSINESS_ID,
            syncStatus = SyncStatus.SYNCED.name,
            isDeleted = false,
            vehicleId = null,
            vehicleNumber = "WB-06-J-4412",
            vehicleLabel = "Tata 407 Decor Pickup",
            documentType = "FITNESS",
            documentNumber = "FC-KOL-2027-019",
            expiryDate = now + 110 * DAY_MS, // Valid (emerald)
            reminderDaysBefore = 15,
            renewalCost = 4200.0,
            notes = "RTO Beltala inspection cleared"
        )
    )
}
