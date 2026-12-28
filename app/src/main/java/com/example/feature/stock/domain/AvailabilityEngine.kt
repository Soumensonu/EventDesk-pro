package com.example.feature.stock.domain

import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.database.stock.InventoryMasterEntity
import java.util.concurrent.TimeUnit

object AvailabilityEngine {
    const val ONE_DAY_MS: Long = 24L * 60L * 60L * 1000L
    const val SIX_HOURS_MS: Long = 6L * 60L * 60L * 1000L

    /**
     * Block Window = [dispatchDate .. returnDate + cleaningBufferDays]
     */
    fun blockWindowEnd(returnDate: Long, cleaningBufferDays: Int, bufferEnabled: Boolean = true): Long {
        val extra = if (bufferEnabled) cleaningBufferDays.coerceAtLeast(0) * ONE_DAY_MS else 0L
        return returnDate + extra
    }

    fun windowsOverlap(startA: Long, endA: Long, startB: Long, endB: Long): Boolean {
        return startA <= endB && startB <= endA
    }

    /**
     * Calculates Available Own Qty and auto-splits requestedQty into Own Allocated vs Shortage to Rent.
     */
    fun checkAvailability(
        item: InventoryMasterEntity,
        requestedQty: Int,
        dispatchDate: Long,
        returnDate: Long,
        cleaningBufferDays: Int,
        allAllocations: List<EventStockAllocationEntity>,
        eventNamesById: Map<String, String>,
        excludeAllocationId: String? = null,
        excludeEventId: String? = null,
        cleaningBufferEnabled: Boolean = true
    ): AvailabilityResult {
        val reqStart = dispatchDate
        val reqEnd = blockWindowEnd(returnDate, cleaningBufferDays, cleaningBufferEnabled)

        val overlapping = allAllocations.filter { alloc ->
            alloc.inventoryItemId == item.id &&
                alloc.id != excludeAllocationId &&
                (excludeEventId == null || alloc.eventId != excludeEventId) &&
                alloc.status != AllocationStatus.CLEARED.name &&
                alloc.ownAllocatedQty > 0 &&
                windowsOverlap(
                    reqStart,
                    reqEnd,
                    alloc.dispatchDate,
                    blockWindowEnd(alloc.returnDate, alloc.cleaningBufferDays, cleaningBufferEnabled)
                )
        }

        val bookedByOthers = overlapping.sumOf { it.ownAllocatedQty }
        val usableOwn = (item.totalOwnQty - item.underRepairQty - item.writtenOffQty).coerceAtLeast(0)
        val availableOwn = (usableOwn - bookedByOthers).coerceAtLeast(0)

        val recommendedOwn = if (item.ownershipMode == OwnershipMode.RENT_ONLY.name) {
            0
        } else {
            minOf(requestedQty.coerceAtLeast(0), availableOwn)
        }
        val shortageToRent = (requestedQty.coerceAtLeast(0) - recommendedOwn).coerceAtLeast(0)

        val clashes = overlapping.map { alloc ->
            StockClashDetail(
                conflictingEventId = alloc.eventId,
                conflictingEventName = eventNamesById[alloc.eventId] ?: alloc.eventId,
                conflictingQty = alloc.ownAllocatedQty,
                blockWindowLabel = "${formatStockDate(alloc.dispatchDate)} – ${formatStockDate(blockWindowEnd(alloc.returnDate, alloc.cleaningBufferDays, cleaningBufferEnabled))}"
            )
        }

        val hasClash = item.ownershipMode != OwnershipMode.RENT_ONLY.name &&
            requestedQty > availableOwn &&
            overlapping.isNotEmpty()

        return AvailabilityResult(
            itemId = item.id,
            totalOwnQty = item.totalOwnQty,
            underRepairQty = item.underRepairQty,
            bookedByOthersQty = bookedByOthers,
            availableOwnQty = availableOwn,
            recommendedOwnAlloc = recommendedOwn,
            shortageToRent = shortageToRent,
            hasClash = hasClash,
            clashes = clashes,
            writtenOffQty = item.writtenOffQty
        )
    }

    /**
     * Counts all active own allocations that currently exceed available own stock on their dates.
     */
    fun countActiveClashes(
        items: List<InventoryMasterEntity>,
        allocations: List<EventStockAllocationEntity>,
        cleaningBufferEnabled: Boolean = true
    ): Int {
        val byItem = items.associateBy { it.id }
        var clashCount = 0
        allocations.filter { it.status != AllocationStatus.CLEARED.name && it.ownAllocatedQty > 0 }.forEach { alloc ->
            val item = byItem[alloc.inventoryItemId] ?: return@forEach
            if (item.ownershipMode == OwnershipMode.RENT_ONLY.name) return@forEach
            val res = checkAvailability(
                item = item,
                requestedQty = alloc.ownAllocatedQty,
                dispatchDate = alloc.dispatchDate,
                returnDate = alloc.returnDate,
                cleaningBufferDays = alloc.cleaningBufferDays,
                allAllocations = allocations,
                eventNamesById = emptyMap(),
                excludeAllocationId = alloc.id,
                cleaningBufferEnabled = cleaningBufferEnabled
            )
            if (res.hasClash) clashCount++
        }
        return clashCount
    }

    /**
     * Detects vendor allocations within 6 hours of returnDeadline or overdue.
     */
    fun findReturnDeadlineAlerts(
        allocations: List<EventStockAllocationEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): List<DeadlineAlert> {
        return allocations.mapNotNull { alloc ->
            if (alloc.rentedQty <= 0) return@mapNotNull null
            if (alloc.status == AllocationStatus.CLEARED.name) return@mapNotNull null
            val remainingMs = alloc.returnDeadline - nowMs
            if (remainingMs <= SIX_HOURS_MS) {
                DeadlineAlert(
                    allocationId = alloc.id,
                    itemName = alloc.itemName,
                    vendorName = alloc.vendorName.ifBlank { "Unassigned Vendor" },
                    isOverdue = remainingMs < 0L,
                    hoursRemaining = TimeUnit.MILLISECONDS.toHours(remainingMs)
                )
            } else null
        }.sortedBy { it.hoursRemaining }
    }

    fun calculateVendorPenalty(damagedQty: Int, missingQty: Int, item: InventoryMasterEntity?): Long {
        val rate = item?.vendorPenaltyRate ?: 0L
        return (damagedQty.coerceAtLeast(0) + missingQty.coerceAtLeast(0)).toLong() * rate
    }

    fun calculateClientRecovery(damagedQty: Int, missingQty: Int, item: InventoryMasterEntity?): Long {
        val rate = item?.clientRecoveryRate ?: 0L
        return (damagedQty.coerceAtLeast(0) + missingQty.coerceAtLeast(0)).toLong() * rate
    }
}
