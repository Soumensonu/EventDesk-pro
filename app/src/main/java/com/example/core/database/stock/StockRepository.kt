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
import com.example.feature.stock.domain.IncidentSeverity
import com.example.feature.stock.domain.SettlementStatus
import com.example.feature.stock.domain.StockTransactionType
import com.example.feature.stock.domain.StockType
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class StockRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val inventoryDao = db.inventoryMasterDao()
    private val vendorDao = db.vendorDao()
    private val allocDao = db.eventStockAllocationDao()
    private val challanDao = db.challanDao()
    private val txDao = db.stockTransactionDao()
    private val vendorCatalogDao = db.vendorCatalogDao()
    private val priceHistoryDao = db.vendorPriceHistoryDao()
    private val incidentDao = db.vendorIncidentDao()
    private val kitDao = db.stockKitDao()
    private val linkedItemDao = db.eventLinkedItemDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val inventory: Flow<List<InventoryMasterEntity>> = inventoryDao.observeAll()
    val vendors: Flow<List<VendorEntity>> = vendorDao.observeAll()
    val allocations: Flow<List<EventStockAllocationEntity>> = allocDao.observeAll()
    val challans: Flow<List<ChallanEntity>> = challanDao.observeAllChallans()
    val challanItems: Flow<List<ChallanItemEntity>> = challanDao.observeAllChallanItems()
    val stockTransactions: Flow<List<StockTransactionEntity>> = txDao.observeAll()
    val vendorCatalog: Flow<List<VendorCatalogItemEntity>> = vendorCatalogDao.observeAll()
    val vendorPriceHistory: Flow<List<VendorPriceHistoryEntity>> = priceHistoryDao.observeAll()
    val vendorIncidents: Flow<List<VendorIncidentEntity>> = incidentDao.observeAll()
    val kits: Flow<List<StockKitEntity>> = kitDao.observeAllKits()
    val kitItems: Flow<List<StockKitItemEntity>> = kitDao.observeAllKitItems()
    val eventLinkedItems: Flow<List<EventLinkedItemEntity>> = linkedItemDao.observeAll()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (inventoryDao.countAll() == 0) {
            inventoryDao.upsertAll(StockSeedData.starterInventory(now))
        } else {
            // Ensure one-time consumables appear for upgraded v7 -> v8 installs without duplicating
            val existingIds = inventoryDao.observeAll().first().map { it.id }.toSet()
            val consumables = StockSeedData.starterInventory(now).filter {
                it.stockType == StockType.ONE_TIME_CONSUMABLE.name && it.id !in existingIds
            }
            if (consumables.isNotEmpty()) inventoryDao.upsertAll(consumables)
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
        if (vendorCatalogDao.countAll() == 0) {
            vendorCatalogDao.upsertAll(StockSeedData.starterVendorCatalog(now))
        }
        if (priceHistoryDao.countAll() == 0) {
            priceHistoryDao.upsertAll(StockSeedData.starterPriceHistory(now))
        }
        if (incidentDao.countAll() == 0) {
            incidentDao.upsertAll(StockSeedData.starterIncidents(now))
        }
        if (kitDao.countKits() == 0) {
            val (kits, kitItems) = StockSeedData.starterKits(now)
            kitDao.upsertKits(kits)
            kitDao.upsertKitItems(kitItems)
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
        // Auto-record vendor price history when rate is set or changed on an event allocation
        if (agreedRate > 0L) {
            upsertVendorRate(
                vendorId = vendorId,
                itemName = existing.itemName,
                unit = inventoryDao.getById(existing.inventoryItemId)?.unit ?: "pcs",
                newRate = agreedRate.toDouble(),
                source = "EVENT_CHALLAN",
                eventId = existing.eventId,
                note = "Rate used on event allocation",
                actor = actor
            )
        }
    }

    // ---- GROUP 7: STOCK IN (PURCHASE) & PHYSICAL AUDIT ----

    suspend fun recordStockInPurchase(
        inventoryItemId: String,
        addedQty: Int,
        unitPrice: Double,
        supplierName: String,
        note: String,
        actor: String
    ) {
        if (addedQty <= 0) return
        val now = System.currentTimeMillis()
        val item = inventoryDao.getById(inventoryItemId) ?: return
        val newTotal = item.totalOwnQty + addedQty
        val updatedCost = if (unitPrice > 0.0) unitPrice else item.purchaseCostPrice
        inventoryDao.upsert(
            item.copy(
                totalOwnQty = newTotal,
                purchaseCostPrice = updatedCost,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        val txId = "stx_${UUID.randomUUID().toString().take(8)}"
        txDao.insert(
            StockTransactionEntity(
                id = txId,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                inventoryItemId = inventoryItemId,
                transactionType = StockTransactionType.PURCHASE_IN.name,
                quantityDelta = addedQty,
                unitPrice = updatedCost,
                supplierName = supplierName.trim(),
                eventId = null,
                note = note.trim().ifBlank { "Stock purchased" },
                timestamp = now
            )
        )
        enqueueAndAudit("STOCK_TRANSACTION", txId, "PURCHASE_IN", "${item.itemName} +$addedQty ${item.unit}", actor)
    }

    suspend fun recordPhysicalAudit(
        inventoryItemId: String,
        actualQty: Int,
        note: String,
        actor: String
    ): Int {
        val now = System.currentTimeMillis()
        val item = inventoryDao.getById(inventoryItemId) ?: return 0
        val safeActual = actualQty.coerceAtLeast(0)
        val variance = safeActual - item.totalOwnQty
        inventoryDao.upsert(
            item.copy(
                totalOwnQty = safeActual,
                lastAuditDate = now,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        if (variance != 0) {
            val txType = if (variance > 0) {
                StockTransactionType.AUDIT_ADJUSTMENT_FOUND.name
            } else {
                StockTransactionType.AUDIT_ADJUSTMENT_LOST.name
            }
            val txId = "stx_${UUID.randomUUID().toString().take(8)}"
            txDao.insert(
                StockTransactionEntity(
                    id = txId,
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    inventoryItemId = inventoryItemId,
                    transactionType = txType,
                    quantityDelta = variance,
                    unitPrice = item.purchaseCostPrice,
                    supplierName = "Physical Audit",
                    eventId = null,
                    note = note.trim().ifBlank { "Counted $safeActual (was ${item.totalOwnQty})" },
                    timestamp = now
                )
            )
            enqueueAndAudit("STOCK_TRANSACTION", txId, "AUDIT", "${item.itemName}: variance $variance", actor)
        } else {
            enqueueAndAudit("INVENTORY_MASTER", item.id, "AUDIT_OK", "${item.itemName}: matched $safeActual", actor)
        }
        return variance
    }

    suspend fun logConsumableOut(
        inventoryItemId: String,
        qtyOut: Int,
        eventId: String?,
        note: String,
        actor: String
    ) {
        if (qtyOut <= 0) return
        val now = System.currentTimeMillis()
        val item = inventoryDao.getById(inventoryItemId) ?: return
        val newQty = (item.totalOwnQty - qtyOut).coerceAtLeast(0)
        val revenue = qtyOut * item.clientSellingRate
        inventoryDao.upsert(
            item.copy(
                totalOwnQty = newQty,
                totalEventsUsed = item.totalEventsUsed + 1,
                cumulativeDispatchedQty = item.cumulativeDispatchedQty + qtyOut,
                totalRevenueEarned = item.totalRevenueEarned + revenue,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        val txId = "stx_${UUID.randomUUID().toString().take(8)}"
        txDao.insert(
            StockTransactionEntity(
                id = txId,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                inventoryItemId = inventoryItemId,
                transactionType = StockTransactionType.CONSUMABLE_OUT.name,
                quantityDelta = -qtyOut,
                unitPrice = item.clientSellingRate,
                supplierName = "",
                eventId = eventId,
                note = note.trim().ifBlank { "Issued for event" },
                timestamp = now
            )
        )
        enqueueAndAudit("STOCK_TRANSACTION", txId, "CONSUMABLE_OUT", "${item.itemName} -$qtyOut ${item.unit}", actor)
    }

    // ---- GROUP 7: VENDOR CRM, RATE CHART, PRICE HISTORY & INCIDENTS ----

    suspend fun upsertVendorRate(
        vendorId: String,
        itemName: String,
        unit: String,
        newRate: Double,
        source: String = "MANUAL_UPDATE",
        eventId: String? = null,
        note: String = "",
        actor: String,
        existingCatalogId: String? = null
    ) {
        val now = System.currentTimeMillis()
        val cleanName = itemName.trim()
        if (cleanName.isBlank()) return

        val existing = existingCatalogId?.let { vendorCatalogDao.getById(it) }
            ?: vendorCatalogDao.findByVendorAndItem(vendorId, cleanName)

        if (existing == null) {
            val catId = "vc_${UUID.randomUUID().toString().take(8)}"
            vendorCatalogDao.upsert(
                VendorCatalogItemEntity(
                    id = catId,
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    vendorId = vendorId,
                    itemName = cleanName,
                    unit = unit.trim().ifBlank { "pcs" },
                    currentRate = newRate,
                    currentRateDate = now,
                    previousRate = null,
                    previousRateDate = null,
                    notes = note.trim()
                )
            )
            priceHistoryDao.insert(
                VendorPriceHistoryEntity(
                    id = "vph_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    vendorId = vendorId,
                    catalogItemId = catId,
                    itemName = cleanName,
                    rate = newRate,
                    effectiveDate = now,
                    eventId = eventId,
                    source = source,
                    note = note.trim().ifBlank { "Initial rate added" }
                )
            )
            enqueueAndAudit("VENDOR_RATE", catId, "CREATE", "$cleanName @ ₹$newRate", actor)
        } else {
            val rateChanged = kotlin.math.abs(existing.currentRate - newRate) > 0.001
            vendorCatalogDao.upsert(
                existing.copy(
                    itemName = cleanName,
                    unit = unit.trim().ifBlank { existing.unit },
                    previousRate = if (rateChanged) existing.currentRate else existing.previousRate,
                    previousRateDate = if (rateChanged) existing.currentRateDate else existing.previousRateDate,
                    currentRate = newRate,
                    currentRateDate = if (rateChanged) now else existing.currentRateDate,
                    notes = note.trim().ifBlank { existing.notes },
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name
                )
            )
            if (rateChanged) {
                priceHistoryDao.insert(
                    VendorPriceHistoryEntity(
                        id = "vph_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        vendorId = vendorId,
                        catalogItemId = existing.id,
                        itemName = cleanName,
                        rate = newRate,
                        effectiveDate = now,
                        eventId = eventId,
                        source = source,
                        note = note.trim().ifBlank { "Updated from ₹${existing.currentRate.toLong()}" }
                    )
                )
                enqueueAndAudit("VENDOR_RATE", existing.id, "UPDATE", "$cleanName: ₹${existing.currentRate.toLong()} -> ₹${newRate.toLong()}", actor)
            }
        }
    }

    suspend fun deleteVendorCatalogItem(id: String, actor: String) {
        vendorCatalogDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("VENDOR_RATE", id, "DELETE", "Removed vendor rate item", actor)
    }

    suspend fun logVendorIncident(
        vendorId: String,
        eventId: String?,
        incidentType: String,
        severity: String,
        description: String,
        photoUri: String?,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        val id = "vinc_${UUID.randomUUID().toString().take(8)}"
        incidentDao.upsert(
            VendorIncidentEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                vendorId = vendorId,
                eventId = eventId,
                incidentType = incidentType,
                severity = severity,
                description = description.trim(),
                photoUri = photoUri,
                incidentDate = now
            )
        )
        recalculateVendorReliability(vendorId, actor)
        enqueueAndAudit("VENDOR_INCIDENT", id, "CREATE", "$incidentType ($severity)", actor)
    }

    suspend fun deleteVendorIncident(id: String, vendorId: String, actor: String) {
        incidentDao.softDelete(id, System.currentTimeMillis())
        recalculateVendorReliability(vendorId, actor)
        enqueueAndAudit("VENDOR_INCIDENT", id, "DELETE", "Removed incident", actor)
    }

    private suspend fun recalculateVendorReliability(vendorId: String, actor: String) {
        val vendor = vendorDao.getById(vendorId) ?: return
        val incidents = incidentDao.getForVendor(vendorId)
        val penalty = incidents.sumOf { inc ->
            runCatching { IncidentSeverity.valueOf(inc.severity).penaltyWeight }.getOrDefault(0.3)
        }
        val score = ((5.0 - penalty).coerceIn(1.0, 5.0) * 10.0).roundToInt() / 10.0
        vendorDao.upsert(
            vendor.copy(
                reliabilityScore = score,
                totalFaultsCount = incidents.size,
                updatedAt = System.currentTimeMillis(),
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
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
        // Safe deduplicated usage & ROI counter (counted once per unique dispatched challan)
        if (type == ChallanType.OWN_DISPATCH || type == ChallanType.VENDOR_IN) {
            for (ci in items) {
                val marker = "[CH:$challanId:${ci.inventoryItemId}]"
                if (txDao.countByMarker("%$marker%") > 0) continue
                val master = inventoryDao.getById(ci.inventoryItemId) ?: continue
                val isConsumable = master.stockType == StockType.ONE_TIME_CONSUMABLE.name
                val earned = if (isConsumable) {
                    ci.expectedQty * master.clientSellingRate
                } else {
                    ci.expectedQty * master.defaultRentalRate.toDouble()
                }
                inventoryDao.upsert(
                    master.copy(
                        totalOwnQty = if (isConsumable && type == ChallanType.OWN_DISPATCH) {
                            (master.totalOwnQty - ci.expectedQty).coerceAtLeast(0)
                        } else master.totalOwnQty,
                        totalEventsUsed = master.totalEventsUsed + 1,
                        cumulativeDispatchedQty = master.cumulativeDispatchedQty + ci.expectedQty,
                        totalRevenueEarned = master.totalRevenueEarned + earned,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
                txDao.insert(
                    StockTransactionEntity(
                        id = "stx_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        inventoryItemId = master.id,
                        transactionType = if (isConsumable) StockTransactionType.CONSUMABLE_OUT.name else StockTransactionType.DISPATCH_COUNT.name,
                        quantityDelta = if (isConsumable) -ci.expectedQty else 0,
                        unitPrice = if (isConsumable) master.clientSellingRate else master.defaultRentalRate.toDouble(),
                        supplierName = vendorName,
                        eventId = eventId,
                        note = "$marker $challanNumber dispatched (${ci.expectedQty} ${master.unit})",
                        timestamp = now
                    )
                )
            }
            if (vendorId != null) {
                val vendor = vendorDao.getById(vendorId)
                if (vendor != null) {
                    vendorDao.upsert(
                        vendor.copy(
                            totalDealsCount = vendor.totalDealsCount + 1,
                            updatedAt = now,
                            updatedBy = actor,
                            syncStatus = SyncStatus.PENDING.name
                        )
                    )
                }
            }
        }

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

    // ---- GROUP 12 (BATCH 3): KITS / COMBO PACKS & EVENT LINKED ITEMS ----

    suspend fun saveKitWithItems(
        kit: StockKitEntity,
        items: List<Pair<String, Double>>, // (stockItemId, defaultQty)
        itemNotes: Map<String, String> = emptyMap(),
        actor: String
    ): StockKitEntity {
        val now = System.currentTimeMillis()
        val kitId = kit.id.ifBlank { "kit_${UUID.randomUUID().toString().take(8)}" }
        val normalized = kit.copy(
            id = kitId,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            name = kit.name.trim()
        )
        kitDao.upsertKit(normalized)
        kitDao.softDeleteItemsForKit(kitId, now)
        val entities = items
            .filter { it.first.isNotBlank() && it.second > 0.0 }
            .map { (stockId, qty) ->
                StockKitItemEntity(
                    id = "ki_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    kitId = kitId,
                    stockItemId = stockId,
                    defaultQty = qty,
                    notes = itemNotes[stockId].orEmpty().trim()
                )
            }
        if (entities.isNotEmpty()) {
            kitDao.upsertKitItems(entities)
        }
        enqueueAndAudit("STOCK_KIT", kitId, "UPSERT", "${normalized.name} (${entities.size} items)", actor)
        return normalized
    }

    suspend fun deleteKit(kitId: String, actor: String) {
        val now = System.currentTimeMillis()
        kitDao.softDeleteItemsForKit(kitId, now)
        kitDao.softDeleteKit(kitId, now)
        enqueueAndAudit("STOCK_KIT", kitId, "DELETE", "Deleted stock kit", actor)
    }

    suspend fun saveLinkedItem(item: EventLinkedItemEntity, actor: String): EventLinkedItemEntity {
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            id = item.id.ifBlank { "lnk_${UUID.randomUUID().toString().take(8)}" },
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false
        )
        linkedItemDao.upsert(normalized)
        enqueueAndAudit(
            "EVENT_LINKED_ITEM",
            normalized.id,
            "UPSERT",
            "Linked ${normalized.stockItemId} (${normalized.ratioPerGuest}/guest)",
            actor
        )
        return normalized
    }

    suspend fun deleteLinkedItem(id: String, actor: String) {
        linkedItemDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("EVENT_LINKED_ITEM", id, "DELETE", "Removed linked item rule", actor)
    }

    /**
     * Automatically updates matching EventStockAllocation quantities when guest count changes.
     * Skips rows where auto-scale is OFF or a manual override is set.
     * Returns the count of linked items recalculated.
     */
    suspend fun recalculateLinkedItemsForEvent(
        eventId: String,
        newGuestCount: Int,
        actor: String
    ): Int {
        val linked = linkedItemDao.getForEvent(eventId)
        if (linked.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val eventAllocs = allocDao.observeForEvent(eventId).first()
        var recalculated = 0

        for (rule in linked) {
            if (!rule.isAutoScaled || rule.manualOverrideQty != null) continue
            val raw = newGuestCount.coerceAtLeast(0) * rule.ratioPerGuest
            val scaledQty = if (rule.roundUpMode == "EXACT") {
                kotlin.math.round(raw).toInt()
            } else {
                kotlin.math.ceil(raw).toInt()
            }.coerceAtLeast(0)

            recalculated += 1
            val existingAlloc = eventAllocs.firstOrNull { it.inventoryItemId == rule.stockItemId }
            if (existingAlloc != null) {
                val master = inventoryDao.getById(rule.stockItemId)
                val maxOwn = master?.totalOwnQty ?: existingAlloc.ownAllocatedQty
                val ownAlloc = scaledQty.coerceAtMost(maxOwn)
                val rentAlloc = (scaledQty - ownAlloc).coerceAtLeast(0)
                if (existingAlloc.totalRequiredQty != scaledQty) {
                    allocDao.upsert(
                        existingAlloc.copy(
                            totalRequiredQty = scaledQty,
                            ownAllocatedQty = ownAlloc,
                            rentedQty = rentAlloc,
                            updatedAt = now,
                            updatedBy = actor,
                            syncStatus = SyncStatus.PENDING.name
                        )
                    )
                }
            }
        }
        if (recalculated > 0) {
            enqueueAndAudit(
                "EVENT_LINKED_ITEM",
                eventId,
                "RECALC",
                "Recalculated $recalculated linked stock item(s) for $newGuestCount guests",
                actor
            )
        }
        return recalculated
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
