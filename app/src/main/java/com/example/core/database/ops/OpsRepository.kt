package com.example.core.database.ops

import android.content.Context
import com.example.core.database.finance.ClientQuotationEntity
import com.example.core.database.finance.LedgerEntryEntity
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.EventRecord
import com.example.core.types.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID
import kotlin.math.roundToLong

class OpsRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val maintenanceDao = db.maintenanceDao()
    private val complianceDao = db.vehicleComplianceDao()
    private val clientDao = db.clientProfileDao()
    private val inventoryDao = db.inventoryMasterDao()
    private val ledgerDao = db.ledgerEntryDao()
    private val eventDao = db.eventDao()
    private val quotationDao = db.clientQuotationDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val maintenanceRecords: Flow<List<MaintenanceRecordEntity>> = maintenanceDao.observeAll()
    val vehicleCompliance: Flow<List<VehicleComplianceEntity>> = complianceDao.observeAll()
    val clientProfiles: Flow<List<ClientProfileEntity>> = clientDao.observeAll()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (maintenanceDao.countAll() == 0) {
            maintenanceDao.upsertAll(OpsSeedData.starterMaintenance(now))
        }
        if (complianceDao.countAll() == 0) {
            complianceDao.upsertAll(OpsSeedData.starterVehicleCompliance(now))
        }
        syncClientsFromDatabase(SeedData.OWNER_BUSINESS_ID)
    }

    suspend fun saveMaintenanceRecord(
        record: MaintenanceRecordEntity,
        isOwner: Boolean,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        val id = record.id.ifBlank { "mnt_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (record.id.isNotBlank()) maintenanceDao.getById(record.id) else null

        // Auto Stock Lock / Unlock logic
        val oldItemId = existing?.inventoryItemId
        val oldLockedQty = if (existing?.status == "IN_SERVICE") existing.quantity.coerceAtLeast(0) else 0
        val newItemId = record.inventoryItemId
        val newLockedQty = if (record.status == "IN_SERVICE") record.quantity.coerceAtLeast(1) else 0

        if (oldItemId == newItemId) {
            val delta = newLockedQty - oldLockedQty
            if (newItemId != null && delta != 0) {
                adjustInventoryUnderRepair(newItemId, delta, actor)
            }
        } else {
            if (oldItemId != null && oldLockedQty > 0) {
                adjustInventoryUnderRepair(oldItemId, -oldLockedQty, actor)
            }
            if (newItemId != null && newLockedQty > 0) {
                adjustInventoryUnderRepair(newItemId, newLockedQty, actor)
            }
        }

        val normalized = record.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            quantity = record.quantity.coerceAtLeast(1)
        )
        maintenanceDao.upsert(normalized)

        // If saved directly as COMPLETED with actualCost > 0 on a newly created ticket, log expense
        if (existing == null && normalized.status == "COMPLETED" && normalized.actualCost > 0.0) {
            appendMaintenanceExpenseLedger(normalized, isOwner, actor, now)
        }

        enqueueAndAudit(
            entityType = "MAINTENANCE",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "${normalized.itemName} (${normalized.status}, qty ${normalized.quantity})",
            actor = actor
        )
    }

    suspend fun markMaintenanceCompleted(
        recordId: String,
        actualCost: Double,
        billPhotoUri: String?,
        completionNote: String,
        isOwner: Boolean,
        actor: String
    ) {
        val existing = maintenanceDao.getById(recordId) ?: return
        val now = System.currentTimeMillis()
        val wasInService = existing.status == "IN_SERVICE"

        if (wasInService && existing.inventoryItemId != null) {
            adjustInventoryUnderRepair(existing.inventoryItemId, -existing.quantity.coerceAtLeast(1), actor)
        }

        val updated = existing.copy(
            status = "COMPLETED",
            completedDate = now,
            actualCost = actualCost.coerceAtLeast(0.0),
            billPhotoUri = billPhotoUri ?: existing.billPhotoUri,
            notes = if (completionNote.isNotBlank()) completionNote.trim() else existing.notes,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name
        )
        maintenanceDao.upsert(updated)

        if (wasInService && updated.actualCost > 0.0) {
            appendMaintenanceExpenseLedger(updated, isOwner, actor, now)
        }

        enqueueAndAudit(
            entityType = "MAINTENANCE",
            entityId = recordId,
            op = "COMPLETE",
            summary = "Completed ${updated.itemName} (₹${updated.actualCost.roundToLong()})",
            actor = actor
        )
    }

    suspend fun deleteMaintenanceRecord(recordId: String, actor: String) {
        val existing = maintenanceDao.getById(recordId) ?: return
        if (existing.status == "IN_SERVICE" && existing.inventoryItemId != null) {
            adjustInventoryUnderRepair(existing.inventoryItemId, -existing.quantity.coerceAtLeast(1), actor)
        }
        val now = System.currentTimeMillis()
        maintenanceDao.softDelete(recordId, now)
        enqueueAndAudit("MAINTENANCE", recordId, "DELETE", "Deleted maintenance ticket ${existing.itemName}", actor)
    }

    private suspend fun adjustInventoryUnderRepair(itemId: String, delta: Int, actor: String) {
        val inv = inventoryDao.getById(itemId) ?: return
        val nextRepair = (inv.underRepairQty + delta).coerceIn(0, inv.totalOwnQty.coerceAtLeast(0))
        inventoryDao.upsert(
            inv.copy(
                underRepairQty = nextRepair,
                updatedAt = System.currentTimeMillis(),
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
    }

    private suspend fun appendMaintenanceExpenseLedger(
        record: MaintenanceRecordEntity,
        isOwner: Boolean,
        actor: String,
        now: Long
    ) {
        val amountLong = record.actualCost.roundToLong().coerceAtLeast(0L)
        if (amountLong <= 0L) return
        val entryId = "led_mnt_${record.id}_${UUID.randomUUID().toString().take(4)}"
        ledgerDao.insert(
            LedgerEntryEntity(
                id = entryId,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                eventId = "GLOBAL_OVERHEAD",
                partyType = "MISC",
                partyId = record.id,
                partyName = record.workshopOrTechName.ifBlank { "Maintenance Workshop" },
                direction = "EXPENSE",
                category = "MAINTENANCE_EXPENSE",
                amount = amountLong,
                paymentMode = "CASH",
                referenceNote = "${record.itemName} • ${record.serviceType.replace('_', ' ')}",
                billPhotoUri = record.billPhotoUri,
                approvalStatus = if (isOwner) "APPROVED" else "PENDING_APPROVAL",
                loggedByRole = if (isOwner) "OWNER" else actor,
                loggedByName = actor,
                timestamp = now
            )
        )
        enqueueAndAudit(
            entityType = "LEDGER_ENTRY",
            entityId = entryId,
            op = "MAINTENANCE_EXPENSE",
            summary = "Auto-logged ₹$amountLong maintenance expense for ${record.itemName}",
            actor = actor
        )
    }

    suspend fun saveVehicleCompliance(entity: VehicleComplianceEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = entity.id.ifBlank { "vc_${UUID.randomUUID().toString().take(8)}" }
        complianceDao.upsert(
            entity.copy(
                id = id,
                workspaceId = entity.workspaceId.ifBlank { SeedData.OWNER_WORKSPACE_ID },
                ownerBusinessId = entity.ownerBusinessId.ifBlank { SeedData.OWNER_BUSINESS_ID },
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false
            )
        )
        enqueueAndAudit(
            entityType = "VEHICLE_COMPLIANCE",
            entityId = id,
            op = "UPSERT",
            summary = "${entity.vehicleNumber} ${entity.documentType}",
            actor = actor
        )
    }

    suspend fun deleteVehicleCompliance(id: String, actor: String) {
        complianceDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("VEHICLE_COMPLIANCE", id, "DELETE", "Removed vehicle compliance document", actor)
    }

    suspend fun saveClientProfile(client: ClientProfileEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = client.id.ifBlank { "cli_${UUID.randomUUID().toString().take(8)}" }
        clientDao.upsert(
            client.copy(
                id = id,
                workspaceId = client.workspaceId.ifBlank { SeedData.OWNER_WORKSPACE_ID },
                ownerBusinessId = client.ownerBusinessId.ifBlank { SeedData.OWNER_BUSINESS_ID },
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false
            )
        )
        enqueueAndAudit("CLIENT_PROFILE", id, "UPSERT", "Saved client ${client.clientName}", actor)
    }

    suspend fun deleteClientProfile(id: String, actor: String) {
        clientDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("CLIENT_PROFILE", id, "DELETE", "Removed client profile", actor)
    }

    /**
     * Auto-populates client profiles from existing events and quotations without duplicating phone or name.
     */
    suspend fun syncClientsFromDatabase(actor: String) {
        val existingClients = clientDao.getAll()
        val existingPhones = existingClients.mapNotNull { normalizePhone(it.phone).takeIf(String::isNotBlank) }.toMutableSet()
        val existingNames = existingClients.map { it.clientName.trim().lowercase() }.toMutableSet()

        val events = eventDao.observeActive().first()
        val quotations = quotationDao.observeAll().first()
        val now = System.currentTimeMillis()
        val toInsert = mutableListOf<ClientProfileEntity>()

        quotations.forEach { q: ClientQuotationEntity ->
            val phoneKey = normalizePhone(q.clientPhone)
            val nameKey = q.clientName.trim().lowercase()
            if (nameKey.isBlank()) return@forEach
            val alreadyExists = (phoneKey.isNotBlank() && phoneKey in existingPhones) || nameKey in existingNames
            if (!alreadyExists) {
                toInsert.add(
                    ClientProfileEntity(
                        id = "cli_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.SYNCED.name,
                        isDeleted = false,
                        clientName = q.clientName.trim(),
                        phone = q.clientPhone.trim(),
                        address = q.clientAddress.trim(),
                        tags = "FAMILY"
                    )
                )
                if (phoneKey.isNotBlank()) existingPhones.add(phoneKey)
                existingNames.add(nameKey)
            }
        }

        events.forEach { ev ->
            val phoneKey = normalizePhone(ev.clientPhone)
            val nameKey = ev.clientName.trim().lowercase()
            if (nameKey.isBlank()) return@forEach
            val alreadyExists = (phoneKey.isNotBlank() && phoneKey in existingPhones) || nameKey in existingNames
            if (!alreadyExists) {
                toInsert.add(
                    ClientProfileEntity(
                        id = "cli_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.SYNCED.name,
                        isDeleted = false,
                        clientName = ev.clientName.trim(),
                        phone = ev.clientPhone.trim(),
                        address = ev.venue.trim(),
                        tags = if (ev.categoryLabel.contains("Corporate", true)) "CORPORATE" else "FAMILY"
                    )
                )
                if (phoneKey.isNotBlank()) existingPhones.add(phoneKey)
                existingNames.add(nameKey)
            }
        }

        if (toInsert.isNotEmpty()) {
            clientDao.upsertAll(toInsert)
        }
    }

    suspend fun syncClientsFromEventRecords(events: List<EventRecord>, actor: String) {
        val existingClients = clientDao.getAll()
        val existingPhones = existingClients.mapNotNull { normalizePhone(it.phone).takeIf(String::isNotBlank) }.toMutableSet()
        val existingNames = existingClients.map { it.clientName.trim().lowercase() }.toMutableSet()
        val now = System.currentTimeMillis()
        val toInsert = mutableListOf<ClientProfileEntity>()

        events.forEach { ev ->
            val phoneKey = normalizePhone(ev.clientPhone)
            val nameKey = ev.clientName.trim().lowercase()
            if (nameKey.isBlank()) return@forEach
            if ((phoneKey.isNotBlank() && phoneKey in existingPhones) || nameKey in existingNames) return@forEach
            toInsert.add(
                ClientProfileEntity(
                    id = "cli_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.SYNCED.name,
                    isDeleted = false,
                    clientName = ev.clientName.trim(),
                    phone = ev.clientPhone.trim(),
                    address = ev.venue.trim(),
                    tags = if (ev.categoryLabel.contains("Corporate", true)) "CORPORATE" else "FAMILY"
                )
            )
            if (phoneKey.isNotBlank()) existingPhones.add(phoneKey)
            existingNames.add(nameKey)
        }
        if (toInsert.isNotEmpty()) clientDao.upsertAll(toInsert)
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

    companion object {
        fun normalizePhone(raw: String): String = raw.filter(Char::isDigit).takeLast(10)
    }
}
