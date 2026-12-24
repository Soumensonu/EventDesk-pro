package com.example.feature.stock.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.stock.ChallanEntity
import com.example.core.database.stock.ChallanItemEntity
import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.database.stock.InventoryMasterEntity
import com.example.core.database.stock.StockRepository
import com.example.core.database.stock.VendorEntity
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
    val challanItems: List<ChallanItemEntity> = emptyList()
) {
    fun allocationsForEvent(eventId: String): List<EventStockAllocationEntity> =
        allocations.filter { it.eventId == eventId }

    fun challansForEvent(eventId: String): List<ChallanEntity> =
        challans.filter { it.eventId == eventId }.sortedByDescending { it.timestamp }

    fun itemsForChallan(challanId: String): List<ChallanItemEntity> =
        challanItems.filter { it.challanId == challanId }

    fun inventoryById(itemId: String): InventoryMasterEntity? =
        inventory.firstOrNull { it.id == itemId }

    fun activeClashesCount(cleaningBufferEnabled: Boolean = true): Int =
        AvailabilityEngine.countActiveClashes(inventory, allocations, cleaningBufferEnabled)

    fun returnDeadlineAlerts(nowMs: Long = System.currentTimeMillis()): List<DeadlineAlert> =
        AvailabilityEngine.findReturnDeadlineAlerts(allocations, nowMs)

    fun deadlinesAlertCount(nowMs: Long = System.currentTimeMillis()): Int =
        returnDeadlineAlerts(nowMs).size
}

class StockViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StockRepository(application.applicationContext)
    private val seeded = MutableStateFlow(false)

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
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StockDataState()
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
}
