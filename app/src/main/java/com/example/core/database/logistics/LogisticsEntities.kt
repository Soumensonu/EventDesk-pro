package com.example.core.database.logistics

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "guests")
data class GuestEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val guestName: String,
    val phone: String,
    val groupOrFamilyName: String,
    val sideTag: String, // BRIDE_SIDE | GROOM_SIDE | VIP | SPEAKER_EXEC | GENERAL
    val isVip: Boolean,
    val isOutstation: Boolean,
    val dietTag: String, // NON_VEG | VEG | JAIN | DIABETIC | SPECIAL
    val specialNote: String,
    val arrivalDateTime: Long?,
    val departureDateTime: Long?,
    val trainOrFlightNo: String,
    val rsvpStatus: String // CONFIRMED | ARRIVED | DEPARTED
)

@Entity(tableName = "lodging_properties")
data class LodgingPropertyEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val hotelName: String,
    val address: String,
    val managerPhone: String,
    val checkInRuleTime: String,
    val checkOutRuleTime: String,
    val defaultRoomRate: Long,
    val extraMattressRate: Long,
    val vendorId: String?
)

@Entity(tableName = "room_allocations")
data class RoomAllocationEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val propertyId: String,
    val roomNumber: String,
    val floorTag: String, // GROUND_FLOOR | LIFT_ACCESS | UPPER_FLOOR
    val sideZone: String,
    val assignedGuestNames: String,
    val guestCount: Int,
    val extraMattressCount: Int,
    val roomServiceExtrasCost: Long,
    val lateCheckoutPenalty: Long,
    val checkInStatus: String, // BOOKED | CHECKED_IN | CHECKED_OUT
    val notes: String
)

@Entity(tableName = "vehicle_bookings")
data class VehicleBookingEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val vehicleType: String, // DECORATED_CAR | SEDAN | SUV | TEMPO_TRAVELLER | BUS | SHUTTLE | GOODS_VAN
    val vehicleNumber: String,
    val driverName: String,
    val driverPhone: String,
    val vendorId: String?,
    val baseFare: Long,
    val extraKmOrHrCharge: Long,
    val driverBhattaFood: Long,
    val nightHaltCharge: Long,
    val tollParkingCharge: Long,
    val floralDecorTimingNote: String
)

@Entity(tableName = "trip_schedules")
data class TripScheduleEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val vehicleId: String,
    val tripTitle: String,
    val guestNames: String,
    val pickupLocation: String,
    val dropLocation: String,
    val scheduledTime: Long,
    val actualDepartureTime: Long?,
    val actualArrivalTime: Long?,
    val status: String // SCHEDULED | ON_THE_WAY | COMPLETED
)

@Entity(tableName = "printing_orders")
data class PrintingOrderEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val itemType: String, // INVITATION_CARD | FLEX_BANNER | STAGE_BACKDROP | HOARDING | ROLLUP_STANDEE | WELCOME_BOARD | POSTER | MENU_CARD | CORPORATE_ID_BADGE | BROCHURE | STICKER | CUSTOM
    val itemName: String,
    val pricingMode: String, // SQ_FT | PER_PIECE
    val widthFt: Double,
    val heightFt: Double,
    val quantity: Int,
    val materialSpec: String,
    val pressVendorId: String?,
    val pressVendorName: String,
    val vendorUnitRate: Long,
    val clientUnitRate: Long,
    val designCharge: Long,
    val workflowStage: String, // CONTENT_RECEIVED | DESIGNING | CLIENT_PROOF_APPROVED | SENT_TO_PRESS | DELIVERED_MOUNTED
    val proofPhotoUri: String?,
    val proofApprovedAt: Long?,
    val deliveryDeadline: Long?,
    val notes: String
)

@Entity(tableName = "event_checklists")
data class EventChecklistEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val subEventId: String?,
    val category: String, // RITUAL_DASHAKARMA | VENUE_SETUP | CORPORATE_AV | PUBLIC_PERMISSIONS | GENERATOR_SOUND | CUSTOM
    val title: String,
    val assignedPersonOrVendor: String,
    val phone: String,
    val estimatedCost: Long,
    val dueDateTime: Long?,
    val dependencyNote: String,
    val isCompleted: Boolean,
    val notes: String
)

@Entity(tableName = "finance_sync_records")
data class FinanceSyncRecordEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val lodgingTotal: Long,
    val travelsTotal: Long,
    val printingVendorTotal: Long,
    val printingClientTotal: Long,
    val syncedAt: Long,
    val notes: String
)
