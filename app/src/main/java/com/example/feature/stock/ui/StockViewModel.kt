package com.example.feature.stock.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.stock.ChallanEntity
import com.example.core.database.stock.ChallanItemEntity
import com.example.core.database.stock.EventLinkedItemEntity
import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.StockKitEntity
import com.example.core.database.stock.StockKitItemEntity
import com.example.core.database.stock.StockRepository
import com.example.core.database.stock.StockTransactionEntity
import com.example.core.database.stock.VendorCatalogItemEntity
import com.example.core.database.stock.VendorEntity
import com.example.core.database.stock.VendorIncidentEntity
import com.example.core.database.stock.VendorPriceHistoryEntity
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.stock.domain.AvailabilityEngine
import com.example.feature.stock.domain.ChallanType
import com.example.feature.stock.domain.DeadlineAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class StockDataState(
    val isReady: Boolean = false,
    val inventory: List<InventoryMasterEntity> = emptyList(),
    val vendors: List<VendorEntity> = emptyList(),
    val allocations: List<EventStockAllocationEntity> = emptyList(),
    val challans: List<ChallanEntity> = emptyList(),
    val challanItems: List<ChallanItemEntity> = emptyList(),
    val stockTransactions: List<StockTransactionEntity> = emptyList(),
    val vendorCatalog: List<VendorCatalogItemEntity> = emptyList(),
    val vendorPriceHistory: List<VendorPriceHistoryEntity> = emptyList(),
    val vendorIncidents: List<VendorIncidentEntity> = emptyList(),
    val kits: List<StockKitEntity> = emptyList(),
    val kitItems: List<StockKitItemEntity> = emptyList(),
    val eventLinkedItems: List<EventLinkedItemEntity> = emptyList()
) {
    fun allocationsForEvent(eventId: String): List<EventStockAllocationEntity> =
        allocations.filter { it.eventId == eventId }

    fun allocationsForVendor(vendorId: String): List<EventStockAllocationEntity> =
        allocations.filter { it.vendorId == vendorId }.sortedByDescending { it.eventDate }

    fun challansForEvent(eventId: String): List<ChallanEntity> =
        challans.filter { it.eventId == eventId }.sortedByDescending { it.timestamp }

    fun itemsForChallan(challanId: String): List<ChallanItemEntity> =
        challanItems.filter { it.challanId == challanId }

    fun inventoryById(itemId: String): InventoryMasterEntity? =
        inventory.firstOrNull { it.id == itemId }

    fun vendorById(vendorId: String): VendorEntity? =
        vendors.firstOrNull { it.id == vendorId }

    fun catalogForVendor(vendorId: String): List<VendorCatalogItemEntity> =
        vendorCatalog.filter { it.vendorId == vendorId }.sortedBy { it.itemName }

    fun priceHistoryForVendor(vendorId: String): List<VendorPriceHistoryEntity> =
        vendorPriceHistory.filter { it.vendorId == vendorId }.sortedByDescending { it.effectiveDate }

    fun incidentsForVendor(vendorId: String): List<VendorIncidentEntity> =
        vendorIncidents.filter { it.vendorId == vendorId }.sortedByDescending { it.incidentDate }

    fun transactionsForItem(itemId: String): List<StockTransactionEntity> =
        stockTransactions.filter { it.inventoryItemId == itemId }.sortedByDescending { it.timestamp }

    fun activeClashesCount(cleaningBufferEnabled: Boolean = true): Int =
        AvailabilityEngine.countActiveClashes(inventory, allocations, cleaningBufferEnabled)

    fun returnDeadlineAlerts(nowMs: Long = System.currentTimeMillis()): List<DeadlineAlert> =
        AvailabilityEngine.findReturnDeadlineAlerts(allocations, nowMs)

    fun deadlinesAlertCount(nowMs: Long = System.currentTimeMillis()): Int =
        returnDeadlineAlerts(nowMs).size

    val lowStockConsumablesCount: Int
        get() = inventory.count {
            it.stockType == "ONE_TIME_CONSUMABLE" && it.lowStockThreshold > 0 && it.totalOwnQty <= it.lowStockThreshold
        }

    fun kitById(kitId: String): StockKitEntity? =
        kits.firstOrNull { it.id == kitId }

    fun itemsForKit(kitId: String): List<StockKitItemEntity> =
        kitItems.filter { it.kitId == kitId }

    fun linkedItemsForEvent(eventId: String): List<EventLinkedItemEntity> =
        eventLinkedItems.filter { it.eventId == eventId }
}

class StockViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StockRepository(application.applicationContext)
    private val seeded = MutableStateFlow(false)

    private val crmFlow = combine(
        repository.stockTransactions,
        repository.vendorCatalog,
        repository.vendorPriceHistory,
        repository.vendorIncidents
    ) { txs, cat, hist, inc ->
        CrmPart(txs, cat, hist, inc)
    }

    private val batch3Flow = combine(
        repository.kits,
        repository.kitItems,
        repository.eventLinkedItems
    ) { kits, kitItems, linked ->
        Triple(kits, kitItems, linked)
    }

    val state: StateFlow<StockDataState> = combine(
        seeded,
        repository.inventory,
        repository.vendors,
        repository.allocations,
        repository.challans
    ) { isReady, inv, vendors, allocs, challans ->
        StockDataState(
            isReady = isReady,
            inventory = inv,
            vendors = vendors,
            allocations = allocs,
            challans = challans
        )
    }.combine(repository.challanItems) { partial, items ->
        partial.copy(challanItems = items)
    }.combine(crmFlow) { partial, crm ->
        partial.copy(
            stockTransactions = crm.txs,
            vendorCatalog = crm.cat,
            vendorPriceHistory = crm.hist,
            vendorIncidents = crm.inc
        )
    }.combine(batch3Flow) { partial, (kits, kitItems, linked) ->
        partial.copy(
            kits = kits,
            kitItems = kitItems,
            eventLinkedItems = linked
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StockDataState()
    )

    private data class CrmPart(
        val txs: List<StockTransactionEntity>,
        val cat: List<VendorCatalogItemEntity>,
        val hist: List<VendorPriceHistoryEntity>,
        val inc: List<VendorIncidentEntity>
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            seeded.value = true
        }
    }

    fun saveInventoryItem(item: InventoryMasterEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            val normalized = if (item.id.isBlank()) {
                item.copy(
                    id = "inv_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = System.currentTimeMillis(),
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false
                )
            } else {
                item
            }
            repository.saveInventoryItem(normalized, actor)
            onDone?.invoke()
        }
    }

    fun deleteInventoryItem(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteInventoryItem(id, actor)
            onDone?.invoke()
        }
    }

    fun saveVendor(vendor: VendorEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            val normalized = if (vendor.id.isBlank()) {
                vendor.copy(
                    id = "vnd_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = System.currentTimeMillis(),
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false
                )
            } else {
                vendor
            }
            repository.saveVendor(normalized, actor)
            onDone?.invoke()
        }
    }

    fun deleteVendor(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteVendor(id, actor)
            onDone?.invoke()
        }
    }

    fun saveAllocation(allocation: EventStockAllocationEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            val normalized = if (allocation.id.isBlank()) {
                allocation.copy(
                    id = "alc_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = SeedData.OWNER_WORKSPACE_ID,
                    ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                    updatedAt = System.currentTimeMillis(),
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false
                )
            } else {
                allocation
            }
            repository.saveAllocation(normalized, actor)
            onDone?.invoke()
        }
    }

    fun deleteAllocation(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteAllocation(id, actor)
            onDone?.invoke()
        }
    }

    fun assignVendor(
        allocationId: String,
        vendorId: String,
        vendorName: String,
        agreedRate: Long,
        returnDeadlineMs: Long,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.assignVendorToAllocation(
                allocationId = allocationId,
                vendorId = vendorId,
                vendorName = vendorName,
                agreedRate = agreedRate,
                returnDeadlineMs = returnDeadlineMs,
                actor = actor
            )
            onDone?.invoke()
        }
    }

    fun createChallan(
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
        actor: String,
        onCreated: ((ChallanEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val created = repository.createChallan(
                eventId = eventId,
                type = type,
                vendorId = vendorId,
                vendorName = vendorName,
                vehicleNumber = vehicleNumber,
                driverPhone = driverPhone,
                supervisorName = supervisorName,
                returnDeadline = returnDeadline,
                notes = notes,
                proofPhotoUri = proofPhotoUri,
                items = items,
                actor = actor
            )
            onCreated?.invoke(created)
        }
    }

    fun updateChallanItemReturn(
        itemId: String,
        goodQty: Int,
        damagedQty: Int,
        missingQty: Int,
        defectNote: String,
        damagePhotoUri: String?,
        applyClientRecovery: Boolean,
        writeOffMissingOwn: Boolean,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.updateChallanItemReturn(
                itemId = itemId,
                goodQty = goodQty,
                damagedQty = damagedQty,
                missingQty = missingQty,
                defectNote = defectNote,
                damagePhotoUri = damagePhotoUri,
                applyClientRecovery = applyClientRecovery,
                writeOffMissingOwn = writeOffMissingOwn,
                actor = actor
            )
            onDone?.invoke()
        }
    }

    fun recordStockInPurchase(
        inventoryItemId: String,
        addedQty: Int,
        unitPrice: Double,
        supplierName: String,
        note: String,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.recordStockInPurchase(inventoryItemId, addedQty, unitPrice, supplierName, note, actor)
            onDone?.invoke()
        }
    }

    fun recordPhysicalAudit(
        inventoryItemId: String,
        actualQty: Int,
        note: String,
        actor: String,
        onDone: ((variance: Int) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val variance = repository.recordPhysicalAudit(inventoryItemId, actualQty, note, actor)
            onDone?.invoke(variance)
        }
    }

    fun logConsumableOut(
        inventoryItemId: String,
        qtyOut: Int,
        eventId: String?,
        note: String,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.logConsumableOut(inventoryItemId, qtyOut, eventId, note, actor)
            onDone?.invoke()
        }
    }

    fun upsertVendorRate(
        vendorId: String,
        itemName: String,
        unit: String,
        newRate: Double,
        source: String = "MANUAL_UPDATE",
        eventId: String? = null,
        note: String = "",
        actor: String,
        existingCatalogId: String? = null,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.upsertVendorRate(vendorId, itemName, unit, newRate, source, eventId, note, actor, existingCatalogId)
            onDone?.invoke()
        }
    }

    fun deleteVendorCatalogItem(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteVendorCatalogItem(id, actor)
            onDone?.invoke()
        }
    }

    fun logVendorIncident(
        vendorId: String,
        eventId: String?,
        incidentType: String,
        severity: String,
        description: String,
        photoUri: String?,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.logVendorIncident(vendorId, eventId, incidentType, severity, description, photoUri, actor)
            onDone?.invoke()
        }
    }

    fun deleteVendorIncident(id: String, vendorId: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteVendorIncident(id, vendorId, actor)
            onDone?.invoke()
        }
    }

    // ---- GROUP 12 (BATCH 3): KITS & GUEST-COUNT LINKED ITEMS ----

    fun saveKitWithItems(
        kit: StockKitEntity,
        items: List<Pair<String, Double>>,
        itemNotes: Map<String, String> = emptyMap(),
        actor: String,
        onDone: ((StockKitEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val saved = repository.saveKitWithItems(kit, items, itemNotes, actor)
            onDone?.invoke(saved)
        }
    }

    fun deleteKit(kitId: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteKit(kitId, actor)
            onDone?.invoke()
        }
    }

    fun saveLinkedItem(
        item: EventLinkedItemEntity,
        actor: String,
        onDone: ((EventLinkedItemEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val saved = repository.saveLinkedItem(item, actor)
            onDone?.invoke(saved)
        }
    }

    fun deleteLinkedItem(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteLinkedItem(id, actor)
            onDone?.invoke()
        }
    }

    fun recalculateLinkedItemsForEvent(
        eventId: String,
        newGuestCount: Int,
        actor: String,
        onDone: ((Int) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val count = repository.recalculateLinkedItemsForEvent(eventId, newGuestCount, actor)
            onDone?.invoke(count)
        }
    }
}
