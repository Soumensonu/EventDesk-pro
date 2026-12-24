package com.example.feature.finance.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.finance.ClientQuotationEntity
import com.example.core.database.finance.FinanceRepository
import com.example.core.database.finance.LedgerEntryEntity
import com.example.core.database.finance.PaymentSlabEntity
import com.example.core.database.finance.PettyCashWalletEntity
import com.example.core.database.finance.StaffAttendanceEntity
import com.example.core.types.EventRecord
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.finance.domain.EventFinanceSnapshot
import com.example.feature.finance.domain.FinanceCalculator
import com.example.feature.finance.domain.SeasonFinanceSummary
import com.example.feature.finance.domain.SupervisorWalletSummary
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.stock.ui.StockDataState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinanceDataState(
    val isReady: Boolean = false,
    val quotations: List<ClientQuotationEntity> = emptyList(),
    val paymentSlabs: List<PaymentSlabEntity> = emptyList(),
    val ledgerEntries: List<LedgerEntryEntity> = emptyList(),
    val pettyCashWallets: List<PettyCashWalletEntity> = emptyList(),
    val staffAttendance: List<StaffAttendanceEntity> = emptyList()
) {
    fun quotationForEvent(eventId: String): ClientQuotationEntity? =
        quotations.firstOrNull { it.eventId == eventId }

    fun slabsForEvent(eventId: String): List<PaymentSlabEntity> =
        paymentSlabs.filter { it.eventId == eventId }

    fun ledgerForEvent(eventId: String): List<LedgerEntryEntity> =
        ledgerEntries.filter { it.eventId == eventId }.sortedByDescending { it.timestamp }

    fun staffForEvent(eventId: String): List<StaffAttendanceEntity> =
        staffAttendance.filter { it.eventId == eventId }

    val pendingPettyCashEntries: List<LedgerEntryEntity>
        get() = ledgerEntries.filter {
            it.category == "PETTY_CASH_SPEND" && it.approvalStatus == "PENDING_APPROVAL"
        }.sortedByDescending { it.timestamp }

    fun snapshotForEvent(
        event: EventRecord,
        cateringState: CateringDataState,
        stockState: StockDataState,
        logisticsState: LogisticsDataState
    ): EventFinanceSnapshot = FinanceCalculator.computeEventSnapshot(
        event = event,
        quotation = quotationForEvent(event.id),
        ledgerEntries = ledgerEntries,
        staffRows = staffAttendance,
        cateringSessions = cateringState.sessions,
        liveCounters = cateringState.liveCounters,
        plateLogs = cateringState.plateLogs,
        stockAllocations = stockState.allocations,
        challans = stockState.challans,
        challanItems = stockState.challanItems,
        lodgingProps = logisticsState.properties,
        rooms = logisticsState.rooms,
        vehicles = logisticsState.vehicles,
        printingOrders = logisticsState.printingOrders,
        bridgeRecord = logisticsState.syncRecordForEvent(event.id)
    )

    fun seasonSummary(
        events: List<EventRecord>,
        cateringState: CateringDataState,
        stockState: StockDataState,
        logisticsState: LogisticsDataState
    ): SeasonFinanceSummary = FinanceCalculator.computeSeasonSummary(
        events = events,
        quotations = quotations,
        ledgerEntries = ledgerEntries,
        staffRows = staffAttendance,
        cateringSessions = cateringState.sessions,
        liveCounters = cateringState.liveCounters,
        plateLogs = cateringState.plateLogs,
        stockAllocations = stockState.allocations,
        challans = stockState.challans,
        challanItems = stockState.challanItems,
        lodgingProps = logisticsState.properties,
        rooms = logisticsState.rooms,
        vehicles = logisticsState.vehicles,
        printingOrders = logisticsState.printingOrders,
        bridgeRecords = logisticsState.financeSyncRecords
    )

    fun supervisorWallet(roleName: String, displayName: String): SupervisorWalletSummary =
        FinanceCalculator.computeSupervisorWallet(roleName, displayName, pettyCashWallets, ledgerEntries)
}

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(application.applicationContext)
    private val seeded = MutableStateFlow(false)

    val state: StateFlow<FinanceDataState> = combine(
        seeded,
        repository.quotations,
        repository.paymentSlabs,
        repository.ledgerEntries,
        repository.pettyCashWallets
    ) { isReady, quotes, slabs, ledger, wallets ->
        FinanceDataState(
            isReady = isReady,
            quotations = quotes,
            paymentSlabs = slabs,
            ledgerEntries = ledger,
            pettyCashWallets = wallets
        )
    }.combine(repository.staffAttendance) { partial, staff ->
        partial.copy(staffAttendance = staff)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FinanceDataState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            seeded.value = true
        }
    }

    fun saveQuotation(q: ClientQuotationEntity, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveQuotation(q, actor)
            onDone?.invoke("Saved ${q.quotationNumber}")
        }
    }

    fun savePaymentSlab(slab: PaymentSlabEntity, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.savePaymentSlab(slab, actor)
            onDone?.invoke("Saved payment slab")
        }
    }

    fun toggleSlabPaid(slab: PaymentSlabEntity, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.toggleSlabPaid(slab, actor, alsoRecordLedger = true)
            onDone?.invoke(if (!slab.isPaid) "Slab marked PAID & added to ledger" else "Slab marked DUE")
        }
    }

    fun deletePaymentSlab(id: String, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.deletePaymentSlab(id, actor)
            onDone?.invoke("Removed payment slab")
        }
    }

    fun appendLedgerEntry(
        eventId: String,
        partyType: String,
        partyId: String,
        partyName: String,
        direction: String,
        category: String,
        amount: Long,
        paymentMode: String,
        referenceNote: String,
        billPhotoUri: String?,
        isOwner: Boolean,
        loggedByRole: String,
        loggedByName: String,
        actor: String,
        onDone: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val saved = repository.appendLedgerEntry(
                eventId = eventId,
                partyType = partyType,
                partyId = partyId,
                partyName = partyName,
                direction = direction,
                category = category,
                amount = amount,
                paymentMode = paymentMode,
                referenceNote = referenceNote,
                billPhotoUri = billPhotoUri,
                isOwner = isOwner,
                loggedByRole = loggedByRole,
                loggedByName = loggedByName,
                actor = actor
            )
            val msg = if (saved.approvalStatus == "APPROVED") {
                "Recorded ₹${saved.amount} in Ledger"
            } else {
                "Submitted ₹${saved.amount} for Owner approval"
            }
            onDone?.invoke(msg)
        }
    }

    fun approveLedgerEntry(entryId: String, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.approveLedgerEntry(entryId, actor)
            onDone?.invoke("Petty cash bill APPROVED")
        }
    }

    fun rejectLedgerEntry(entryId: String, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.rejectLedgerEntry(entryId, actor)
            onDone?.invoke("Petty cash bill REJECTED")
        }
    }

    fun handOverPettyCash(
        eventId: String,
        supervisorId: String,
        supervisorName: String,
        amount: Long,
        notes: String,
        actor: String,
        onDone: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.handOverPettyCash(eventId, supervisorId, supervisorName, amount, notes, actor)
            onDone?.invoke("Handed over ₹$amount to $supervisorName")
        }
    }

    fun saveStaffAttendance(row: StaffAttendanceEntity, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveStaffAttendance(row, actor)
            onDone?.invoke("Saved staff attendance")
        }
    }

    fun settleStaffWage(row: StaffAttendanceEntity, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.settleStaffWage(row, actor)
            onDone?.invoke("Settled ${row.staffName} & logged wage")
        }
    }

    fun deleteStaffAttendance(id: String, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteStaffAttendance(id, actor)
            onDone?.invoke("Removed staff row")
        }
    }

    fun syncSnapshotToEvent(
        snapshot: EventFinanceSnapshot,
        actor: String,
        onDone: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.syncEventFinanceSnapshotToEvent(
                eventId = snapshot.eventId,
                grandClientBill = snapshot.grandClientReceivable,
                totalCollected = snapshot.clientCollected,
                totalVendorPayable = snapshot.totalVendorPayableDue,
                actor = actor
            )
            onDone?.invoke("Synced ${snapshot.eventTitle} P&L to dashboard")
        }
    }
}
