package com.example.feature.finance.domain

import com.example.core.database.catering.CateringSessionEntity
import com.example.core.database.catering.LiveCounterEntity
import com.example.core.database.catering.PlateCountLogEntity
import com.example.core.database.finance.ClientQuotationEntity
import com.example.core.database.finance.LedgerEntryEntity
import com.example.core.database.finance.PettyCashWalletEntity
import com.example.core.database.finance.StaffAttendanceEntity
import com.example.core.database.logistics.FinanceSyncRecordEntity
import com.example.core.database.logistics.LodgingPropertyEntity
import com.example.core.database.logistics.PrintingOrderEntity
import com.example.core.database.logistics.RoomAllocationEntity
import com.example.core.database.logistics.VehicleBookingEntity
import com.example.core.database.stock.ChallanEntity
import com.example.core.database.stock.ChallanItemEntity
import com.example.core.database.stock.EventStockAllocationEntity
import com.example.core.types.EventRecord
import com.example.feature.logistics.domain.LogisticsFinanceAggregator
import kotlin.math.roundToLong

object FinanceCalculator {

    fun computeEventSnapshot(
        event: EventRecord,
        quotation: ClientQuotationEntity?,
        ledgerEntries: List<LedgerEntryEntity>,
        staffRows: List<StaffAttendanceEntity>,
        cateringSessions: List<CateringSessionEntity>,
        liveCounters: List<LiveCounterEntity>,
        plateLogs: List<PlateCountLogEntity>,
        stockAllocations: List<EventStockAllocationEntity>,
        challans: List<ChallanEntity>,
        challanItems: List<ChallanItemEntity>,
        lodgingProps: List<LodgingPropertyEntity>,
        rooms: List<RoomAllocationEntity>,
        vehicles: List<VehicleBookingEntity>,
        printingOrders: List<PrintingOrderEntity>,
        bridgeRecord: FinanceSyncRecordEntity?
    ): EventFinanceSnapshot {
        val evId = event.id
        val evLedger = ledgerEntries.filter { it.eventId == evId }
        val evApproved = evLedger.filter { it.approvalStatus == "APPROVED" }

        // --- GROUP 2: Extra Plates & Outsourced Catering/Counters ---
        val evSessions = cateringSessions.filter { it.eventId == evId }
        val sessionIds = evSessions.map { it.id }.toSet()
        var extraPlatesCount = 0
        var cateringVendorCost = 0L
        var defaultExtraPlateRate = quotation?.extraPlateRate ?: 0L
        evSessions.forEach { session ->
            val served = plateLogs.filter { it.sessionId == session.id }.sumOf { it.deltaPlates }.coerceAtLeast(0)
            val extra = (served - session.confirmedGuests).coerceAtLeast(0)
            extraPlatesCount += extra
            if (defaultExtraPlateRate == 0L && session.clientPlateRate > 0L) {
                defaultExtraPlateRate = session.clientPlateRate
            }
            if (session.cateringMode == "OUTSOURCED_VENDOR") {
                cateringVendorCost += session.vendorPlateRate * served.coerceAtLeast(session.confirmedGuests).toLong()
            } else if (session.cateringMode == "LABOR_CONTRACT") {
                cateringVendorCost += session.laborContractRate * served.coerceAtLeast(session.confirmedGuests).toLong()
            }
        }
        val evCounters = liveCounters.filter { it.sessionId in sessionIds && it.counterMode == "VENDOR_OUTSOURCED" }
        evCounters.forEach { c ->
            cateringVendorCost += if (c.vendorPricingType == "FIXED_CONTRACT") {
                c.rate
            } else {
                c.rate * c.estimatedUnits.coerceAtLeast(1).toLong()
            }
        }
        val autoExtraPlatesAmount = extraPlatesCount.toLong() * defaultExtraPlateRate.coerceAtLeast(0L)

        // --- GROUP 3: Rented Stock, Damage Recovery & Vendor Penalties ---
        val evAllocs = stockAllocations.filter { it.eventId == evId }
        val evChallanIds = challans.filter { it.eventId == evId }.map { it.id }.toSet()
        val evChallanItems = challanItems.filter { it.challanId in evChallanIds }
        val autoClientDamageRecovery = evChallanItems.sumOf { it.clientRecoveryAmount.coerceAtLeast(0L) }
        val stockVendorPenaltyDeduction = evChallanItems.sumOf { it.vendorPenaltyAmount.coerceAtLeast(0L) }
        val stockVendorRentalCost = evAllocs.filter { it.rentedQty > 0 }.sumOf { alloc ->
            val days = if (alloc.pricingBasis == "PER_DAY") {
                val span = ((alloc.returnDate - alloc.eventDate) / 86_400_000L).coerceAtLeast(1L)
                span
            } else 1L
            alloc.rentedQty.toLong() * alloc.agreedVendorRate.coerceAtLeast(0L) * days
        }

        // --- GROUP 5: Lodging, Travels & Printing (Live or Bridge fallback) ---
        val liveLogistics = LogisticsFinanceAggregator.summarize(
            eventId = evId,
            properties = lodgingProps,
            rooms = rooms,
            vehicles = vehicles,
            printingOrders = printingOrders,
            checklists = emptyList()
        )
        val lodgingVendorCost = maxOf(liveLogistics.lodgingTotal, bridgeRecord?.lodgingTotal ?: 0L)
        val travelsVendorCost = maxOf(liveLogistics.travelsTotal, bridgeRecord?.travelsTotal ?: 0L)
        val printingVendorCost = maxOf(liveLogistics.printingVendorTotal, bridgeRecord?.printingVendorTotal ?: 0L)
        val printingClientAddOn = maxOf(liveLogistics.printingClientTotal, bridgeRecord?.printingClientTotal ?: 0L)

        // Pass-through lodging/travels add-on only when explicitly synced via bridge record
        val lodgingClientAddOn = bridgeRecord?.lodgingTotal ?: 0L
        val travelsClientAddOn = bridgeRecord?.travelsTotal ?: 0L

        // --- CLIENT BILL AGGREGATION ---
        val basePackage = quotation?.basePackageAmount ?: event.totalBudget
        val discount = (quotation?.discountAmount ?: 0L).coerceAtLeast(0L)
        val gstEnabled = quotation?.gstEnabled ?: false
        val gstPercent = (quotation?.gstPercent ?: 18.0).coerceIn(0.0, 40.0)
        val taxableSubtotal = (
            basePackage +
                autoExtraPlatesAmount +
                autoClientDamageRecovery +
                lodgingClientAddOn +
                travelsClientAddOn +
                printingClientAddOn -
                discount
            ).coerceAtLeast(0L)
        val gstAmount = if (gstEnabled) (taxableSubtotal * gstPercent / 100.0).roundToLong() else 0L
        val grandClientReceivable = taxableSubtotal + gstAmount

        val ledgerClientCollected = evApproved
            .filter { it.direction == "INCOME" && (it.category == "CLIENT_PAYMENT" || it.category == "DAMAGE_RECOVERY") }
            .sumOf { it.amount }
        val clientCollected = ledgerClientCollected
        val clientBalanceDue = (grandClientReceivable - clientCollected).coerceAtLeast(0L)

        // --- VENDOR UDHAARI & OPERATING COSTS ---
        val ledgerVendorBills = evApproved.filter { it.category == "VENDOR_BILL" }.sumOf { it.amount }
        val ledgerVendorPayments = evApproved.filter { it.category == "VENDOR_PAYMENT" }.sumOf { it.amount }
        val totalVendorGross = cateringVendorCost + stockVendorRentalCost + lodgingVendorCost + travelsVendorCost + printingVendorCost + ledgerVendorBills
        val totalVendorPayableDue = (totalVendorGross - stockVendorPenaltyDeduction - ledgerVendorPayments).coerceAtLeast(0L)

        val approvedGrocerySpend = evApproved.filter { it.category == "GROCERY_BILL" }.sumOf { it.amount }
        val approvedPettyCashSpend = evApproved.filter { it.category == "PETTY_CASH_SPEND" }.sumOf { it.amount }
        val approvedOtherExpense = evApproved.filter { it.category == "OTHER_EXPENSE" || it.category == "MAINTENANCE_EXPENSE" }.sumOf { it.amount }

        val evStaff = staffRows.filter { it.eventId == evId && it.isPresent }
        val staffTotalWages = evStaff.sumOf { (it.dailyWage + it.overtimeAmount).coerceAtLeast(0L) }
        val staffSettledWages = evStaff.filter { it.isSettled }.sumOf { (it.dailyWage + it.overtimeAmount).coerceAtLeast(0L) }
        val staffPendingWages = evStaff.filter { !it.isSettled }.sumOf { (it.dailyWage + it.overtimeAmount - it.advancePaid).coerceAtLeast(0L) }

        val netVendorCost = (totalVendorGross - stockVendorPenaltyDeduction).coerceAtLeast(0L)
        val totalOperatingCost = netVendorCost + approvedGrocerySpend + approvedPettyCashSpend + approvedOtherExpense + staffTotalWages
        val netProfitLoss = grandClientReceivable - totalOperatingCost
        val marginPct = if (grandClientReceivable <= 0L) 0f else (netProfitLoss.toFloat() / grandClientReceivable.toFloat()) * 100f

        val pendingPettyCount = evLedger.count { (it.category == "PETTY_CASH_SPEND" || it.category == "MAINTENANCE_EXPENSE") && it.approvalStatus == "PENDING_APPROVAL" }

        return EventFinanceSnapshot(
            eventId = evId,
            eventTitle = event.title,
            quotation = quotation,
            basePackageAmount = basePackage,
            extraPlatesCount = extraPlatesCount,
            extraPlateRate = defaultExtraPlateRate,
            autoExtraPlatesAmount = autoExtraPlatesAmount,
            autoClientDamageRecovery = autoClientDamageRecovery,
            lodgingClientAddOn = lodgingClientAddOn,
            travelsClientAddOn = travelsClientAddOn,
            printingClientAddOn = printingClientAddOn,
            discountAmount = discount,
            taxableSubtotal = taxableSubtotal,
            gstEnabled = gstEnabled,
            gstPercent = gstPercent,
            gstAmount = gstAmount,
            grandClientReceivable = grandClientReceivable,
            clientCollected = clientCollected,
            clientBalanceDue = clientBalanceDue,
            cateringVendorCost = cateringVendorCost,
            stockVendorRentalCost = stockVendorRentalCost,
            stockVendorPenaltyDeduction = stockVendorPenaltyDeduction,
            lodgingVendorCost = lodgingVendorCost,
            travelsVendorCost = travelsVendorCost,
            printingVendorCost = printingVendorCost,
            ledgerVendorBills = ledgerVendorBills,
            ledgerVendorPayments = ledgerVendorPayments,
            totalVendorGross = totalVendorGross,
            totalVendorPayableDue = totalVendorPayableDue,
            approvedGrocerySpend = approvedGrocerySpend,
            approvedPettyCashSpend = approvedPettyCashSpend,
            approvedOtherExpense = approvedOtherExpense,
            staffTotalWages = staffTotalWages,
            staffSettledWages = staffSettledWages,
            staffPendingWages = staffPendingWages,
            totalOperatingCost = totalOperatingCost,
            netProfitLoss = netProfitLoss,
            profitMarginPercent = marginPct,
            pendingPettyCashCount = pendingPettyCount
        )
    }

    fun buildVendorPayableRows(
        event: EventRecord,
        snapshot: EventFinanceSnapshot,
        ledgerEntries: List<LedgerEntryEntity>
    ): List<VendorPayableRow> {
        val rows = mutableListOf<VendorPayableRow>()
        val evApproved = ledgerEntries.filter { it.eventId == event.id && it.approvalStatus == "APPROVED" }
        val paymentsByParty = evApproved.filter { it.category == "VENDOR_PAYMENT" }
            .groupBy { it.partyName.lowercase() }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        fun addRow(key: String, name: String, tag: String, gross: Long, penalty: Long = 0L) {
            if (gross <= 0L && penalty <= 0L) return
            val paid = paymentsByParty[name.lowercase()] ?: 0L
            rows.add(
                VendorPayableRow(
                    id = "${event.id}_$key",
                    eventId = event.id,
                    eventTitle = event.title,
                    vendorName = name,
                    sourceTag = tag,
                    grossBilled = gross,
                    penaltyDeducted = penalty,
                    paidAmount = paid,
                    balanceDue = (gross - penalty - paid).coerceAtLeast(0L)
                )
            )
        }

        addRow("cat", "Catering & Live Counters", "CATERING", snapshot.cateringVendorCost)
        addRow("stk", "Rented Stock & Props", "STOCK", snapshot.stockVendorRentalCost, snapshot.stockVendorPenaltyDeduction)
        addRow("ldg", "Hotel & Lodging Vendors", "LODGING", snapshot.lodgingVendorCost)
        addRow("trv", "Fleet & Travels Vendors", "TRAVELS", snapshot.travelsVendorCost)
        addRow("prt", "Printing Press Vendors", "PRINTING", snapshot.printingVendorCost)

        evApproved.filter { it.category == "VENDOR_BILL" }
            .groupBy { it.partyName }
            .forEach { (vendorName, bills) ->
                val gross = bills.sumOf { it.amount }
                addRow("bill_${vendorName.hashCode()}", vendorName, "LEDGER", gross)
            }

        return rows.sortedByDescending { it.balanceDue }
    }

    fun computeSupervisorWallet(
        roleName: String,
        displayName: String,
        wallets: List<PettyCashWalletEntity>,
        ledgerEntries: List<LedgerEntryEntity>
    ): SupervisorWalletSummary {
        val handedOver = wallets.filter { it.supervisorId == roleName }.sumOf { it.amountHandedOver }
        val entries = ledgerEntries
            .filter { it.category == "PETTY_CASH_SPEND" && (it.loggedByRole == roleName || it.partyId == roleName) }
            .sortedByDescending { it.timestamp }
        val approved = entries.filter { it.approvalStatus == "APPROVED" }
        val pending = entries.filter { it.approvalStatus == "PENDING_APPROVAL" }
        val rejected = entries.filter { it.approvalStatus == "REJECTED" }
        val approvedSum = approved.sumOf { it.amount }
        return SupervisorWalletSummary(
            supervisorRole = roleName,
            supervisorName = displayName,
            totalHandedOver = handedOver,
            approvedSpent = approvedSum,
            pendingSpent = pending.sumOf { it.amount },
            rejectedSpent = rejected.sumOf { it.amount },
            balanceRemaining = handedOver - approvedSum,
            pendingCount = pending.size,
            approvedCount = approved.size,
            rejectedCount = rejected.size,
            entries = entries
        )
    }

    fun computeSeasonSummary(
        events: List<EventRecord>,
        quotations: List<ClientQuotationEntity>,
        ledgerEntries: List<LedgerEntryEntity>,
        staffRows: List<StaffAttendanceEntity>,
        cateringSessions: List<CateringSessionEntity>,
        liveCounters: List<LiveCounterEntity>,
        plateLogs: List<PlateCountLogEntity>,
        stockAllocations: List<EventStockAllocationEntity>,
        challans: List<ChallanEntity>,
        challanItems: List<ChallanItemEntity>,
        lodgingProps: List<LodgingPropertyEntity>,
        rooms: List<RoomAllocationEntity>,
        vehicles: List<VehicleBookingEntity>,
        printingOrders: List<PrintingOrderEntity>,
        bridgeRecords: List<FinanceSyncRecordEntity>
    ): SeasonFinanceSummary {
        val snapshots = events.map { ev ->
            computeEventSnapshot(
                event = ev,
                quotation = quotations.firstOrNull { it.eventId == ev.id },
                ledgerEntries = ledgerEntries,
                staffRows = staffRows,
                cateringSessions = cateringSessions,
                liveCounters = liveCounters,
                plateLogs = plateLogs,
                stockAllocations = stockAllocations,
                challans = challans,
                challanItems = challanItems,
                lodgingProps = lodgingProps,
                rooms = rooms,
                vehicles = vehicles,
                printingOrders = printingOrders,
                bridgeRecord = bridgeRecords.firstOrNull { it.eventId == ev.id }
            )
        }
        val vendorRows = events.zip(snapshots).flatMap { (ev, snap) ->
            buildVendorPayableRows(ev, snap, ledgerEntries)
        }
        val totalReceivable = snapshots.sumOf { it.grandClientReceivable }
        val totalCollected = snapshots.sumOf { it.clientCollected }
        val totalClientDues = (totalReceivable - totalCollected).coerceAtLeast(0L)
        val totalVendorPayables = snapshots.sumOf { it.totalVendorPayableDue }
        val overheadExpense = ledgerEntries
            .filter { it.eventId == "GLOBAL_OVERHEAD" && it.approvalStatus == "APPROVED" && it.direction == "EXPENSE" }
            .sumOf { it.amount }
        val totalOperatingCost = snapshots.sumOf { it.totalOperatingCost } + overheadExpense
        val netProfitLoss = totalReceivable - totalOperatingCost
        val marginPct = if (totalReceivable <= 0L) 0f else (netProfitLoss.toFloat() / totalReceivable.toFloat()) * 100f
        val collectionRatio = if (totalReceivable <= 0L) 0f else (totalCollected.toFloat() / totalReceivable.toFloat()).coerceIn(0f, 1f)
        val pendingApprovals = ledgerEntries.count { (it.category == "PETTY_CASH_SPEND" || it.category == "MAINTENANCE_EXPENSE") && it.approvalStatus == "PENDING_APPROVAL" }

        return SeasonFinanceSummary(
            totalReceivable = totalReceivable,
            totalCollected = totalCollected,
            totalClientDues = totalClientDues,
            totalVendorPayables = totalVendorPayables,
            totalOperatingCost = totalOperatingCost,
            netProfitLoss = netProfitLoss,
            profitMarginPercent = marginPct,
            collectionRatio = collectionRatio,
            pendingPettyCashApprovals = pendingApprovals,
            eventSnapshots = snapshots,
            vendorPayableRows = vendorRows
        )
    }
}
