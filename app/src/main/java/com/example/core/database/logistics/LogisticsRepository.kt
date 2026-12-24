package com.example.core.database.logistics

import android.content.Context
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.SyncStatus
import com.example.feature.logistics.domain.ChecklistTemplatePack
import com.example.feature.logistics.domain.LogisticsFinanceSummary
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class LogisticsRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val guestDao = db.guestDao()
    private val propertyDao = db.lodgingPropertyDao()
    private val roomDao = db.roomAllocationDao()
    private val vehicleDao = db.vehicleBookingDao()
    private val tripDao = db.tripScheduleDao()
    private val printDao = db.printingOrderDao()
    private val checklistDao = db.eventChecklistDao()
    private val financeSyncDao = db.financeSyncRecordDao()
    private val eventDao = db.eventDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val guests: Flow<List<GuestEntity>> = guestDao.observeAll()
    val properties: Flow<List<LodgingPropertyEntity>> = propertyDao.observeAll()
    val rooms: Flow<List<RoomAllocationEntity>> = roomDao.observeAll()
    val vehicles: Flow<List<VehicleBookingEntity>> = vehicleDao.observeAll()
    val trips: Flow<List<TripScheduleEntity>> = tripDao.observeAll()
    val printingOrders: Flow<List<PrintingOrderEntity>> = printDao.observeAll()
    val checklists: Flow<List<EventChecklistEntity>> = checklistDao.observeAll()
    val financeSyncRecords: Flow<List<FinanceSyncRecordEntity>> = financeSyncDao.observeAll()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (guestDao.countAll() == 0) guestDao.upsertAll(LogisticsSeedData.starterGuests(now))
        if (propertyDao.countAll() == 0) propertyDao.upsertAll(LogisticsSeedData.starterProperties(now))
        if (roomDao.countAll() == 0) roomDao.upsertAll(LogisticsSeedData.starterRooms(now))
        if (vehicleDao.countAll() == 0) vehicleDao.upsertAll(LogisticsSeedData.starterVehicles(now))
        if (tripDao.countAll() == 0) tripDao.upsertAll(LogisticsSeedData.starterTrips(now))
        if (printDao.countAll() == 0) printDao.upsertAll(LogisticsSeedData.starterPrintingOrders(now))
        if (checklistDao.countAll() == 0) checklistDao.upsertAll(LogisticsSeedData.starterChecklists(now))
    }

    suspend fun saveGuest(guest: GuestEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = guest.id.ifBlank { "gst_${UUID.randomUUID().toString().take(8)}" }
        guestDao.upsert(guest.copy(id = id, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("GUEST", id, "UPSERT", "Saved guest ${guest.guestName}", actor)
    }

    suspend fun deleteGuest(id: String, actor: String) {
        guestDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("GUEST", id, "DELETE", "Deleted guest", actor)
    }

    suspend fun saveProperty(property: LodgingPropertyEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = property.id.ifBlank { "prop_${UUID.randomUUID().toString().take(8)}" }
        propertyDao.upsert(property.copy(id = id, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("LODGING_PROPERTY", id, "UPSERT", "Saved hotel ${property.hotelName}", actor)
    }

    suspend fun deleteProperty(id: String, actor: String) {
        propertyDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("LODGING_PROPERTY", id, "DELETE", "Removed hotel property", actor)
    }

    suspend fun saveRoom(room: RoomAllocationEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = room.id.ifBlank { "rm_${UUID.randomUUID().toString().take(8)}" }
        roomDao.upsert(room.copy(id = id, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("ROOM_ALLOCATION", id, "UPSERT", "Room ${room.roomNumber} (${room.checkInStatus})", actor)
    }

    suspend fun deleteRoom(id: String, actor: String) {
        roomDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("ROOM_ALLOCATION", id, "DELETE", "Removed room allocation", actor)
    }

    suspend fun saveVehicle(vehicle: VehicleBookingEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = vehicle.id.ifBlank { "veh_${UUID.randomUUID().toString().take(8)}" }
        vehicleDao.upsert(vehicle.copy(id = id, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("VEHICLE_BOOKING", id, "UPSERT", "Vehicle ${vehicle.vehicleNumber} (${vehicle.driverName})", actor)
    }

    suspend fun deleteVehicle(id: String, actor: String) {
        vehicleDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("VEHICLE_BOOKING", id, "DELETE", "Removed vehicle", actor)
    }

    suspend fun saveTrip(trip: TripScheduleEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = trip.id.ifBlank { "trp_${UUID.randomUUID().toString().take(8)}" }
        tripDao.upsert(trip.copy(id = id, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("TRIP_SCHEDULE", id, "UPSERT", "Trip ${trip.tripTitle} (${trip.status})", actor)
    }

    suspend fun deleteTrip(id: String, actor: String) {
        tripDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("TRIP_SCHEDULE", id, "DELETE", "Removed trip", actor)
    }

    suspend fun savePrintingOrder(order: PrintingOrderEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = order.id.ifBlank { "prt_${UUID.randomUUID().toString().take(8)}" }
        printDao.upsert(order.copy(id = id, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("PRINTING_ORDER", id, "UPSERT", "${order.itemName} (${order.workflowStage})", actor)
    }

    suspend fun deletePrintingOrder(id: String, actor: String) {
        printDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("PRINTING_ORDER", id, "DELETE", "Removed print order", actor)
    }

    suspend fun saveChecklistItem(item: EventChecklistEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = item.id.ifBlank { "eck_${UUID.randomUUID().toString().take(8)}" }
        checklistDao.upsert(item.copy(id = id, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("EVENT_CHECKLIST", id, "UPSERT", "${item.title} (${if (item.isCompleted) "DONE" else "OPEN"})", actor)
    }

    suspend fun deleteChecklistItem(id: String, actor: String) {
        checklistDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("EVENT_CHECKLIST", id, "DELETE", "Removed checklist item", actor)
    }

    suspend fun loadChecklistTemplatePack(eventId: String, pack: ChecklistTemplatePack, actor: String): Int {
        val now = System.currentTimeMillis()
        val entities = pack.items.mapIndexed { idx, spec ->
            EventChecklistEntity(
                id = "eck_${UUID.randomUUID().toString().take(8)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                eventId = eventId,
                subEventId = null,
                category = spec.category.name,
                title = spec.title,
                assignedPersonOrVendor = spec.assignedPersonOrVendor,
                phone = "",
                estimatedCost = spec.estimatedCost,
                dueDateTime = now + (idx + 2) * 3600_000L,
                dependencyNote = spec.dependencyNote,
                isCompleted = false,
                notes = "Loaded from template: ${pack.name}"
            )
        }
        checklistDao.upsertAll(entities)
        enqueueAndAudit("EVENT_CHECKLIST", eventId, "LOAD_TEMPLATE", "Loaded ${entities.size} tasks from ${pack.name}", actor)
        return entities.size
    }

    /**
     * Idempotent 1-tap sync of Lodging + Travels + Printing totals into Event Finance / Client Bill.
     * Tracks previous synced values in finance_sync_records so repeated taps never double-count.
     */
    suspend fun syncLogisticsTotalsToFinance(summary: LogisticsFinanceSummary, actor: String): String {
        val now = System.currentTimeMillis()
        val existingRecord = financeSyncDao.getForEvent(summary.eventId)
        val prevVendorImpact = existingRecord?.let {
            it.lodgingTotal + it.travelsTotal + it.printingVendorTotal
        } ?: 0L
        val prevClientImpact = existingRecord?.printingClientTotal ?: 0L

        val deltaVendor = summary.totalVendorPayableImpact - prevVendorImpact
        val deltaClient = summary.totalClientBillImpact - prevClientImpact

        val eventEntity = eventDao.getById(summary.eventId)
        if (eventEntity != null && (deltaVendor != 0L || deltaClient != 0L)) {
            eventDao.upsert(
                eventEntity.copy(
                    vendorPayable = (eventEntity.vendorPayable + deltaVendor).coerceAtLeast(0L),
                    totalBudget = (eventEntity.totalBudget + deltaClient).coerceAtLeast(0L),
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
        }

        financeSyncDao.upsert(
            FinanceSyncRecordEntity(
                id = existingRecord?.id ?: "fsync_${summary.eventId}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                eventId = summary.eventId,
                lodgingTotal = summary.lodgingTotal,
                travelsTotal = summary.travelsTotal,
                printingVendorTotal = summary.printingVendorTotal,
                printingClientTotal = summary.printingClientTotal,
                syncedAt = now,
                notes = "Auto-linked Lodging + Fleet + Printing totals"
            )
        )
        enqueueAndAudit(
            "FINANCE_SYNC",
            summary.eventId,
            "SYNC_LOGISTICS",
            "Synced Vendor Payable Δ₹$deltaVendor & Client Bill Δ₹$deltaClient",
            actor
        )
        return "Synced Lodging, Fleet & Printing totals to Event Finance"
    }

    private suspend fun enqueueAndAudit(entityType: String, entityId: String, op: String, summary: String, actor: String) {
        val now = System.currentTimeMillis()
        outboxDao.enqueue(
            SyncOutboxEntity(
                id = "out_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                entityType = entityType,
                entityId = entityId,
                operation = op,
                payloadSummary = summary,
                createdAt = now
            )
        )
        auditDao.insert(
            AuditLogEntity(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                action = "$entityType:$op",
                actor = actor,
                details = summary,
                timestamp = now
            )
        )
    }
}
