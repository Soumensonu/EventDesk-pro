package com.example.core.database.stock

import android.content.Context
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.SyncStatus
import com.example.feature.stock.domain.AllocationStatus
import com.example.feature.stock.domain.AvailabilityEngine
import com.example.feature.stock.domain.ChallanStatus
import com.example.feature.stock.domain.ChallanType
import com.example.feature.stock.domain.SettlementStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class StockRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val inventoryDao = db.inventoryMasterDao()
    private val vendorDao = db.vendorDao()
    private val allocDao = db.eventStockAllocationDao()
    private val challanDao = db.challanDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val inventory: Flow<List<InventoryMasterEntity>> = inventoryDao.observeAll()
    val vendors: Flow<List<VendorEntity>> = vendorDao.observeAll()
    val allocations: Flow<List<EventStockAllocationEntity>> = allocDao.observeAll()
    val challans: Flow<List<ChallanEntity>> = challanDao.observeAllChallans()
    val challanItems: Flow<List<ChallanItemEntity>> = challanDao.observeAllChallanItems()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (inventoryDao.countAll() == 0) {
            inventoryDao.upsertAll(StockSeedData.starterInventory(now))
        }
        if (vendorDao.countAll() == 0) {
            vendorDao.upsertAll(StockSeedData.starterVendors(now))
        }
        if (allocDao.countAll() == 0) {
            allocDao.upsertAll(StockSeedData.starterAllocations(now))
        }
        if (challanDao.countChallans() == 0) {
            val (ch, items) = StockSeedData.starterChallans(now)
            challanDao.upsertChallans(ch)
            challanDao.upsertItems(items)
        }
    }

    suspend fun saveInventoryItem(item: InventoryMasterEntity, actor: String) {
        val now = System.currentTimeMillis()
        inventoryDao.upsert(item.copy(updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("INVENTORY_MASTER", item.id, "UPSERT", "Saved ${item.itemName} (Own: ${item.totalOwnQty})", actor)
    }

    suspend fun deleteInventoryItem(id: String, actor: String) {
        inventoryDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("INVENTORY_MASTER", id, "DELETE", "Deleted inventory item", actor)
    }

    suspend fun saveVendor(vendor: VendorEntity, actor: String) {
        val now = System.currentTimeMillis()
        vendorDao.upsert(vendor.copy(updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("VENDOR", vendor.id, "UPSERT", "Saved vendor ${vendor.vendorName}", actor)
    }

    suspend fun deleteVendor(id: String, actor: String) {
        vendorDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("VENDOR", id, "DELETE", "Removed vendor", actor)
    }

    suspend fun saveAllocation(allocation: EventStockAllocationEntity, actor: String) {
        val now = System.currentTimeMillis()
        allocDao.upsert(allocation.copy(updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name))
        enqueueAndAudit("STOCK_ALLOCATION", allocation.id, "UPSERT", "${allocation.itemName}: Own ${allocation.ownAllocatedQty} + Rent ${allocation.rentedQty}", actor)
    }

    suspend fun deleteAllocation(id: String, actor: String) {
        allocDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("STOCK_ALLOCATION", id, "DELETE", "Removed allocation", actor)
    }

    suspend fun assignVendorToAllocation(
        allocationId: String,
        vendorId: String,
        vendorName: String,
        agreedRate: Long,
        returnDeadlineMs: Long,
        actor: String
    ) {
        val existing = allocDao.getById(allocationId) ?: return
        saveAllocation(
            existing.copy(
                vendorId = vendorId,
                vendorName = vendorName,
                agreedVendorRate = agreedRate,
                returnDeadline = returnDeadlineMs
            ),
            actor
        )
    }

    suspend fun createChallan(
        eventId: String,
        type: ChallanType,
        vendorId: String?,
        vendorName: String,
        vehicleNumber: String,
        driverPhone: String,
        supervisorName: String,
        returnDeadline: Long?,
        notes: String,
        proofPhotoUri: String?,
        items: List<ChallanItemEntity>,
        actor: String
    ): ChallanEntity {
        val now = System.currentTimeMillis()
        val count = challanDao.countChallans() + 1
        val challanNumber = String.format(java.util.Locale.US, "CH-2026-%03d", count)
        val challanId = "ch_${UUID.randomUUID().toString().take(8)}"

        val challan = ChallanEntity(
            id = challanId,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            eventId = eventId,
            challanNumber = challanNumber,
            challanType = type.name,
            vendorId = vendorId,
            vendorName = vendorName.ifBlank { if (type.isOwn) "Own Godown" else "Vendor" },
            vehicleNumber = vehicleNumber.trim().uppercase(),
            driverPhone = driverPhone.trim(),
            supervisorName = supervisorName.trim().ifBlank { actor },
            timestamp = now,
            returnDeadline = returnDeadline,
            status = ChallanStatus.OPEN.name,
            proofPhotoUri = proofPhotoUri,
            notes = notes.trim()
        )
        challanDao.upsertChallan(challan)
        challanDao.upsertItems(
            items.map {
                it.copy(
                    id = "chi_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    challanId = challanId
                )
            }
        )
        enqueueAndAudit("CHALLAN", challanId, "CREATE", "Created $challanNumber (${type.badge})", actor)
        return challan
    }

    /**
     * Multi-Trip Partial Return Matcher + Damage/Shortage Double Settlement Engine.
     */
    suspend fun updateChallanItemReturn(
        itemId: String,
        goodQty: Int,
        damagedQty: Int,
        missingQty: Int,
        defectNote: String,
        damagePhotoUri: String?,
        applyClientRecovery: Boolean,
        writeOffMissingOwn: Boolean,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        val item = challanDao.getItemById(itemId) ?: return
        val challan = challanDao.getChallanById(item.challanId) ?: return
        val master = inventoryDao.getById(item.inventoryItemId)

        val isOwnChallan = runCatching { ChallanType.valueOf(challan.challanType).isOwn }.getOrDefault(false)
        val deltaDamaged = (damagedQty - item.damagedQty).coerceAtLeast(0)
        val deltaMissing = (missingQty - item.missingQty).coerceAtLeast(0)

        val vendorPenalty = if (!isOwnChallan) {
            AvailabilityEngine.calculateVendorPenalty(damagedQty, missingQty, master)
        } else 0L

        val clientRecovery = if (applyClientRecovery) {
            AvailabilityEngine.calculateClientRecovery(damagedQty, missingQty, master)
        } else 0L

        val settlement = when {
            damagedQty == 0 && missingQty == 0 && goodQty >= item.expectedQty -> SettlementStatus.WAIVED.name
            vendorPenalty > 0L || clientRecovery > 0L -> SettlementStatus.PENALTY_APPLIED.name
            else -> SettlementStatus.PENDING.name
        }

        challanDao.upsertItem(
            item.copy(
                goodQty = goodQty.coerceAtLeast(0),
                damagedQty = damagedQty.coerceAtLeast(0),
                missingQty = missingQty.coerceAtLeast(0),
                preExistingDefectNote = defectNote.trim(),
                damagePhotoUri = damagePhotoUri ?: item.damagePhotoUri,
                vendorPenaltyAmount = vendorPenalty,
                clientRecoveryAmount = clientRecovery,
                settlementStatus = settlement,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )

        // Update Own Godown repair / write-off counts automatically for Own Stock
        if (master != null && isOwnChallan && (deltaDamaged > 0 || deltaMissing > 0)) {
            inventoryDao.upsert(
                master.copy(
                    underRepairQty = master.underRepairQty + deltaDamaged,
                    writtenOffQty = if (writeOffMissingOwn) master.writtenOffQty + deltaMissing else master.writtenOffQty,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
        }

        // Recompute parent Challan & linked Allocation status
        val allItems = challanDao.getItemsForChallan(challan.id)
        val newChallanStatus = when {
            allItems.any { it.damagedQty > 0 || it.missingQty > 0 } -> ChallanStatus.SHORTAGE_DAMAGE
            allItems.all { it.goodQty >= it.expectedQty } -> ChallanStatus.CLEARED
            allItems.any { it.goodQty > 0 } -> ChallanStatus.PARTIAL_RETURN
            else -> ChallanStatus.OPEN
        }
        challanDao.upsertChallan(
            challan.copy(status = newChallanStatus.name, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name)
        )

        val allocId = item.allocationId
        if (allocId != null) {
            val alloc = allocDao.getById(allocId)
            if (alloc != null) {
                val allocStatus = when (newChallanStatus) {
                    ChallanStatus.CLEARED -> AllocationStatus.CLEARED
                    ChallanStatus.SHORTAGE_DAMAGE -> AllocationStatus.SHORTAGE_DAMAGE
                    ChallanStatus.PARTIAL_RETURN -> AllocationStatus.PARTIAL_RETURN
                    ChallanStatus.OPEN -> AllocationStatus.DISPATCHED
                }
                allocDao.upsert(
                    alloc.copy(status = allocStatus.name, updatedAt = now, updatedBy = actor, syncStatus = SyncStatus.PENDING.name)
                )
            }
        }

        enqueueAndAudit(
            "CHALLAN_ITEM",
            itemId,
            "RETURN_UPDATE",
            "${item.itemName}: Good=$goodQty, Damaged=$damagedQty, Missing=$missingQty",
            actor
        )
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
