package com.example.core.database.logistics

import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.logistics.domain.ChecklistCategory
import com.example.feature.logistics.domain.FloorTag
import com.example.feature.logistics.domain.GuestDietTag
import com.example.feature.logistics.domain.GuestSideTag
import com.example.feature.logistics.domain.PrintItemType
import com.example.feature.logistics.domain.PrintPricingMode
import com.example.feature.logistics.domain.PrintWorkflowStage
import com.example.feature.logistics.domain.RoomCheckInStatus
import com.example.feature.logistics.domain.RsvpStatus
import com.example.feature.logistics.domain.TripStatus
import com.example.feature.logistics.domain.VehicleType

object LogisticsSeedData {
    private const val HOUR_MS = 60L * 60L * 1000L
    private const val DAY_MS = 24L * HOUR_MS

    fun starterGuests(now: Long): List<GuestEntity> = listOf(
        GuestEntity(
            id = "gst_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            guestName = "Mr. Ashoke Sengupta (Dadu)", phone = "+91 98300 41101",
            groupOrFamilyName = "Sengupta Senior Family", sideTag = GuestSideTag.VIP.name,
            isVip = true, isOutstation = true, dietTag = GuestDietTag.DIABETIC.name,
            specialNote = "Needs Ground Floor room — wheelchair friendly",
            arrivalDateTime = now + 2 * HOUR_MS, departureDateTime = now + 2 * DAY_MS,
            trainOrFlightNo = "12302 Howrah Rajdhani", rsvpStatus = RsvpStatus.CONFIRMED.name
        ),
        GuestEntity(
            id = "gst_02", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            guestName = "Mrs. Ananya Chatterjee & Family (4)", phone = "+91 98311 22014",
            groupOrFamilyName = "Bride Maternal Wing", sideTag = GuestSideTag.BRIDE_SIDE.name,
            isVip = false, isOutstation = true, dietTag = GuestDietTag.NON_VEG.name,
            specialNote = "Arriving with 1 infant — milk warmer needed",
            arrivalDateTime = now + 4 * HOUR_MS, departureDateTime = now + 2 * DAY_MS,
            trainOrFlightNo = "6E-2045 CCU Flight", rsvpStatus = RsvpStatus.ARRIVED.name
        ),
        GuestEntity(
            id = "gst_03", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            guestName = "Shri Rameshwar Agarwal (VIP)", phone = "+91 98302 99123",
            groupOrFamilyName = "Groom Business Guests", sideTag = GuestSideTag.GROOM_SIDE.name,
            isVip = true, isOutstation = true, dietTag = GuestDietTag.JAIN.name,
            specialNote = "Strict Jain food (No Onion/Garlic)",
            arrivalDateTime = now + 5 * HOUR_MS, departureDateTime = now + 1 * DAY_MS,
            trainOrFlightNo = "AI-765 Delhi-CCU", rsvpStatus = RsvpStatus.CONFIRMED.name
        ),
        GuestEntity(
            id = "gst_04", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID,
            guestName = "Dr. Vikramaditya Rao (Keynote)", phone = "+91 99001 55410",
            groupOrFamilyName = "Executive Speakers", sideTag = GuestSideTag.SPEAKER_EXEC.name,
            isVip = true, isOutstation = true, dietTag = GuestDietTag.VEG.name,
            specialNote = "Lapel mic + private lounge access",
            arrivalDateTime = now + 1 * DAY_MS, departureDateTime = now + 2 * DAY_MS,
            trainOrFlightNo = "UK-706 BOM-CCU", rsvpStatus = RsvpStatus.CONFIRMED.name
        )
    )

    fun starterProperties(now: Long): List<LodgingPropertyEntity> = listOf(
        LodgingPropertyEntity(
            id = "prop_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            hotelName = "The Peerless Heritage Inn", address = "Esplanade East, Kolkata",
            managerPhone = "+91 98300 77001", checkInRuleTime = "12:00 PM", checkOutRuleTime = "11:00 AM",
            defaultRoomRate = 4800L, extraMattressRate = 900L, vendorId = null
        ),
        LodgingPropertyEntity(
            id = "prop_02", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID,
            hotelName = "Royal Bengal Guest House", address = "Salt Lake Sector III",
            managerPhone = "+91 98304 66210", checkInRuleTime = "01:00 PM", checkOutRuleTime = "10:00 AM",
            defaultRoomRate = 3200L, extraMattressRate = 700L, vendorId = null
        )
    )

    fun starterRooms(now: Long): List<RoomAllocationEntity> = listOf(
        RoomAllocationEntity(
            id = "rm_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, propertyId = "prop_01",
            roomNumber = "G-04", floorTag = FloorTag.GROUND_FLOOR.name, sideZone = "VIP Ground Wing",
            assignedGuestNames = "Ashoke Sengupta & Wife", guestCount = 2,
            extraMattressCount = 0, roomServiceExtrasCost = 450L, lateCheckoutPenalty = 0L,
            checkInStatus = RoomCheckInStatus.CHECKED_IN.name, notes = "Elderly priority room"
        ),
        RoomAllocationEntity(
            id = "rm_02", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, propertyId = "prop_01",
            roomNumber = "205", floorTag = FloorTag.LIFT_ACCESS.name, sideZone = "Bride Wing",
            assignedGuestNames = "Ananya Chatterjee Family", guestCount = 4,
            extraMattressCount = 1, roomServiceExtrasCost = 820L, lateCheckoutPenalty = 0L,
            checkInStatus = RoomCheckInStatus.CHECKED_IN.name, notes = "Extra kettle + warm milk"
        ),
        RoomAllocationEntity(
            id = "rm_03", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, propertyId = "prop_02",
            roomNumber = "302", floorTag = FloorTag.UPPER_FLOOR.name, sideZone = "Groom Wing",
            assignedGuestNames = "Rameshwar Agarwal", guestCount = 2,
            extraMattressCount = 1, roomServiceExtrasCost = 0L, lateCheckoutPenalty = 0L,
            checkInStatus = RoomCheckInStatus.BOOKED.name, notes = "Jain breakfast tray"
        )
    )

    fun starterVehicles(now: Long): List<VehicleBookingEntity> = listOf(
        VehicleBookingEntity(
            id = "veh_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, vehicleType = VehicleType.DECORATED_CAR.name,
            vehicleNumber = "WB-02-AN-9001", driverName = "Raju Mondal", driverPhone = "+91 98305 11221",
            vendorId = null, baseFare = 8500L, extraKmOrHrCharge = 0L, driverBhattaFood = 500L,
            nightHaltCharge = 0L, tollParkingCharge = 250L, floralDecorTimingNote = "Fresh orchid ribbon at 4:00 PM"
        ),
        VehicleBookingEntity(
            id = "veh_02", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, vehicleType = VehicleType.TEMPO_TRAVELLER.name,
            vehicleNumber = "WB-06-TT-4420", driverName = "Bikash Das", driverPhone = "+91 98741 88321",
            vendorId = null, baseFare = 12000L, extraKmOrHrCharge = 1200L, driverBhattaFood = 800L,
            nightHaltCharge = 1000L, tollParkingCharge = 450L, floralDecorTimingNote = ""
        ),
        VehicleBookingEntity(
            id = "veh_03", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, vehicleType = VehicleType.BUS.name,
            vehicleNumber = "WB-19-B-7712", driverName = "Sanjay Yadav", driverPhone = "+91 90077 51234",
            vendorId = null, baseFare = 18500L, extraKmOrHrCharge = 0L, driverBhattaFood = 1000L,
            nightHaltCharge = 1500L, tollParkingCharge = 600L, floralDecorTimingNote = "Baraat front banner mount 6:30 PM"
        )
    )

    fun starterTrips(now: Long): List<TripScheduleEntity> = listOf(
        TripScheduleEntity(
            id = "trp_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, vehicleId = "veh_02",
            tripTitle = "Howrah Station Pickup — Sengupta Family", guestNames = "Ashoke Sengupta & Wife",
            pickupLocation = "Howrah Junction Old Complex Gate 2", dropLocation = "The Peerless Heritage Inn",
            scheduledTime = now + 2 * HOUR_MS, actualDepartureTime = null, actualArrivalTime = null,
            status = TripStatus.SCHEDULED.name
        ),
        TripScheduleEntity(
            id = "trp_02", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, vehicleId = "veh_01",
            tripTitle = "Airport VIP Pickup — Agarwal Family", guestNames = "Rameshwar Agarwal",
            pickupLocation = "Netaji Subhas Airport Gate 3B", dropLocation = "Royal Bengal Guest House",
            scheduledTime = now + 5 * HOUR_MS, actualDepartureTime = null, actualArrivalTime = null,
            status = TripStatus.ON_THE_WAY.name
        ),
        TripScheduleEntity(
            id = "trp_03", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, vehicleId = "veh_03",
            tripTitle = "Baraat Bus — Hotel to Venue", guestNames = "Groom Barat Contingent (42)",
            pickupLocation = "Royal Bengal Guest House", dropLocation = "ITC Royal Bengal Lawn",
            scheduledTime = now + 10 * HOUR_MS, actualDepartureTime = null, actualArrivalTime = null,
            status = TripStatus.SCHEDULED.name
        )
    )

    fun starterPrintingOrders(now: Long): List<PrintingOrderEntity> = listOf(
        PrintingOrderEntity(
            id = "prt_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, itemType = PrintItemType.STAGE_BACKDROP.name,
            itemName = "Royal Reception Stage Backdrop", pricingMode = PrintPricingMode.SQ_FT.name,
            widthFt = 24.0, heightFt = 10.0, quantity = 1, materialSpec = "Star Flex + Wooden Frame",
            pressVendorId = null, pressVendorName = "Sree Guru Offset & Flex",
            vendorUnitRate = 28L, clientUnitRate = 48L, designCharge = 1500L,
            workflowStage = PrintWorkflowStage.DESIGNING.name,
            proofPhotoUri = null, proofApprovedAt = null, deliveryDeadline = now + 18 * HOUR_MS,
            notes = "Hold print until bride's monogram gold foil color is locked!"
        ),
        PrintingOrderEntity(
            id = "prt_02", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, itemType = PrintItemType.INVITATION_CARD.name,
            itemName = "Luxury Box Wedding Invite", pricingMode = PrintPricingMode.PER_PIECE.name,
            widthFt = 0.0, heightFt = 0.0, quantity = 300, materialSpec = "300gsm Matte Card + Gold Emboss",
            pressVendorId = null, pressVendorName = "Navrang Fine Print",
            vendorUnitRate = 65L, clientUnitRate = 110L, designCharge = 2500L,
            workflowStage = PrintWorkflowStage.DELIVERED_MOUNTED.name,
            proofPhotoUri = null, proofApprovedAt = now - 3 * DAY_MS, deliveryDeadline = now - 1 * DAY_MS,
            notes = "Delivered to client home"
        ),
        PrintingOrderEntity(
            id = "prt_03", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, itemType = PrintItemType.WELCOME_BOARD.name,
            itemName = "Haldi & Sangeet Welcome Standees", pricingMode = PrintPricingMode.SQ_FT.name,
            widthFt = 3.0, heightFt = 6.0, quantity = 4, materialSpec = "Vinyl on 5mm Sunboard",
            pressVendorId = null, pressVendorName = "Sree Guru Offset & Flex",
            vendorUnitRate = 55L, clientUnitRate = 90L, designCharge = 800L,
            workflowStage = PrintWorkflowStage.CLIENT_PROOF_APPROVED.name,
            proofPhotoUri = null, proofApprovedAt = now - 6 * HOUR_MS, deliveryDeadline = now + 10 * HOUR_MS,
            notes = "Ready to send to press"
        ),
        PrintingOrderEntity(
            id = "prt_04", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, itemType = PrintItemType.CORPORATE_ID_BADGE.name,
            itemName = "Delegate Lanyard & PVC ID Badges", pricingMode = PrintPricingMode.PER_PIECE.name,
            widthFt = 0.0, heightFt = 0.0, quantity = 250, materialSpec = "PVC Card + Satin Ribbon Lanyard",
            pressVendorId = null, pressVendorName = "City Print House",
            vendorUnitRate = 32L, clientUnitRate = 60L, designCharge = 1200L,
            workflowStage = PrintWorkflowStage.SENT_TO_PRESS.name,
            proofPhotoUri = null, proofApprovedAt = now - 12 * HOUR_MS, deliveryDeadline = now + 1 * DAY_MS,
            notes = "Separate VIP Gold lanyards for 30 speakers"
        )
    )

    fun starterChecklists(now: Long): List<EventChecklistEntity> = listOf(
        EventChecklistEntity(
            id = "eck_01", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, subEventId = null,
            category = ChecklistCategory.RITUAL_DASHAKARMA.name,
            title = "Dashakarma Samagri Box & Brass Kalash Inspection",
            assignedPersonOrVendor = "Pt. Subhasish Banerjee", phone = "+91 98301 23456",
            estimatedCost = 4500L, dueDateTime = now + 6 * HOUR_MS,
            dependencyNote = "Keep ready before Subho Drishti", isCompleted = true, notes = "Verified by bride aunt"
        ),
        EventChecklistEntity(
            id = "eck_02", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, subEventId = null,
            category = ChecklistCategory.VENUE_SETUP.name,
            title = "Mandap Agni Kund & Fresh Jaimala Setup",
            assignedPersonOrVendor = "Maa Tara Florals", phone = "+91 98308 77889",
            estimatedCost = 3200L, dueDateTime = now + 8 * HOUR_MS,
            dependencyNote = "After Pandal truss complete", isCompleted = false, notes = ""
        ),
        EventChecklistEntity(
            id = "eck_03", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_WEDDING_ID, subEventId = null,
            category = ChecklistCategory.GENERATOR_SOUND.name,
            title = "62kVA Diesel Check & 10 PM Sound Cut-Off Notice",
            assignedPersonOrVendor = "Bengal Power Crew", phone = "+91 98744 12009",
            estimatedCost = 6000L, dueDateTime = now + 9 * HOUR_MS,
            dependencyNote = "Mandatory before Baraat DJ", isCompleted = false, notes = ""
        ),
        EventChecklistEntity(
            id = "eck_04", workspaceId = SeedData.OWNER_WORKSPACE_ID, ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now, updatedBy = "SYSTEM", syncStatus = SyncStatus.SYNCED.name, isDeleted = false,
            eventId = SeedData.EVENT_CORPORATE_ID, subEventId = null,
            category = ChecklistCategory.CORPORATE_AV.name,
            title = "LED Wall HDMI Failover & Lapel Mic Battery Check",
            assignedPersonOrVendor = "AudioTech Pro", phone = "+91 98319 44123",
            estimatedCost = 1200L, dueDateTime = now + 18 * HOUR_MS,
            dependencyNote = "2 hours prior to keynote", isCompleted = false, notes = ""
        )
    )
}
