package com.example.core.database.ops

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "maintenance_records")
data class MaintenanceRecordEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val inventoryItemId: String?,
    val itemName: String,
    val category: String, // CATERING_EQUIPMENT | TENT_PANDAL | SOUND_LIGHT | DECOR_PROPS | TRAVELS_VEHICLE | GENERATOR | OTHER
    val quantity: Int = 1,
    val issueDescription: String,
    val serviceType: String, // REPAIR | WELDING | REGULAR_SERVICE | REPLACEMENT_PART
    val workshopOrTechName: String,
    val workshopPhone: String,
    val sentDate: Long,
    val expectedReturnDate: Long?,
    val completedDate: Long?,
    val estimatedCost: Double = 0.0,
    val actualCost: Double = 0.0,
    val billPhotoUri: String? = null,
    val status: String = "IN_SERVICE", // IN_SERVICE | COMPLETED | CANCELLED
    val notes: String = ""
)

@Entity(tableName = "vehicle_compliance")
data class VehicleComplianceEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val vehicleId: String? = null,
    val vehicleNumber: String,
    val vehicleLabel: String,
    val documentType: String, // INSURANCE | FITNESS | PUC | PERMIT | ROAD_TAX | CUSTOM
    val documentNumber: String,
    val expiryDate: Long,
    val reminderDaysBefore: Int = 15,
    val renewalCost: Double = 0.0,
    val notes: String = ""
)

@Entity(tableName = "client_profiles")
data class ClientProfileEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val clientName: String,
    val phone: String,
    val alternatePhone: String = "",
    val email: String = "",
    val address: String = "",
    val preferencesNote: String = "",
    val tags: String = "", // Comma-separated: VIP,REPEAT,CORPORATE,FAMILY
    val totalEventsCount: Int = 0,
    val totalBilledAmount: Double = 0.0,
    val totalPaidAmount: Double = 0.0,
    val lastEventDate: Long? = null
)
