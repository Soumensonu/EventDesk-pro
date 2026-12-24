package com.example.feature.logistics.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.logistics.EventChecklistEntity
import com.example.core.database.logistics.FinanceSyncRecordEntity
import com.example.core.database.logistics.GuestEntity
import com.example.core.database.logistics.LodgingPropertyEntity
import com.example.core.database.logistics.LogisticsRepository
import com.example.core.database.logistics.PrintingOrderEntity
import com.example.core.database.logistics.RoomAllocationEntity
import com.example.core.database.logistics.TripScheduleEntity
import com.example.core.database.logistics.VehicleBookingEntity
import com.example.feature.logistics.domain.ChecklistTemplatePack
import com.example.feature.logistics.domain.LogisticsFinanceAggregator
import com.example.feature.logistics.domain.LogisticsFinanceSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LogisticsDataState(
    val isReady: Boolean = false,
    val guests: List<GuestEntity> = emptyList(),
    val properties: List<LodgingPropertyEntity> = emptyList(),
    val rooms: List<RoomAllocationEntity> = emptyList(),
    val vehicles: List<VehicleBookingEntity> = emptyList(),
    val trips: List<TripScheduleEntity> = emptyList(),
    val printingOrders: List<PrintingOrderEntity> = emptyList(),
    val checklists: List<EventChecklistEntity> = emptyList(),
    val financeSyncRecords: List<FinanceSyncRecordEntity> = emptyList()
) {
    fun guestsForEvent(eventId: String): List<GuestEntity> = guests.filter { it.eventId == eventId }
    fun propertiesForEvent(eventId: String): List<LodgingPropertyEntity> = properties.filter { it.eventId == eventId }
    fun roomsForEvent(eventId: String): List<RoomAllocationEntity> = rooms.filter { it.eventId == eventId }
    fun vehiclesForEvent(eventId: String): List<VehicleBookingEntity> = vehicles.filter { it.eventId == eventId }
    fun tripsForEvent(eventId: String): List<TripScheduleEntity> = trips.filter { it.eventId == eventId }.sortedBy { it.scheduledTime }
    fun printingForEvent(eventId: String): List<PrintingOrderEntity> = printingOrders.filter { it.eventId == eventId }
    fun checklistsForEvent(eventId: String): List<EventChecklistEntity> = checklists.filter { it.eventId == eventId }
    fun syncRecordForEvent(eventId: String): FinanceSyncRecordEntity? = financeSyncRecords.firstOrNull { it.eventId == eventId }

    fun financeSummaryForEvent(eventId: String): LogisticsFinanceSummary =
        LogisticsFinanceAggregator.summarize(
            eventId = eventId,
            properties = properties,
            rooms = rooms,
            vehicles = vehicles,
            printingOrders = printingOrders,
            checklists = checklists
        )
}

class LogisticsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LogisticsRepository(application.applicationContext)
    private val seeded = MutableStateFlow(false)

    private val coreFlow = combine(
        seeded,
        repository.guests,
        repository.properties,
        repository.rooms,
        repository.vehicles
    ) { isReady, guests, props, rooms, vehicles ->
        LogisticsDataState(
            isReady = isReady,
            guests = guests,
            properties = props,
            rooms = rooms,
            vehicles = vehicles
        )
    }

    private val secondaryFlow = combine(
        repository.trips,
        repository.printingOrders,
        repository.checklists,
        repository.financeSyncRecords
    ) { trips, prints, checks, syncs ->
        Quadruple(trips, prints, checks, syncs)
    }

    val state: StateFlow<LogisticsDataState> = combine(coreFlow, secondaryFlow) { core, sec ->
        core.copy(
            trips = sec.first,
            printingOrders = sec.second,
            checklists = sec.third,
            financeSyncRecords = sec.fourth
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LogisticsDataState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            seeded.value = true
        }
    }

    fun saveGuest(guest: GuestEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.saveGuest(guest, actor); onDone?.invoke() }
    }

    fun deleteGuest(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.deleteGuest(id, actor); onDone?.invoke() }
    }

    fun saveProperty(property: LodgingPropertyEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.saveProperty(property, actor); onDone?.invoke() }
    }

    fun deleteProperty(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.deleteProperty(id, actor); onDone?.invoke() }
    }

    fun saveRoom(room: RoomAllocationEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.saveRoom(room, actor); onDone?.invoke() }
    }

    fun deleteRoom(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.deleteRoom(id, actor); onDone?.invoke() }
    }

    fun saveVehicle(vehicle: VehicleBookingEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.saveVehicle(vehicle, actor); onDone?.invoke() }
    }

    fun deleteVehicle(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.deleteVehicle(id, actor); onDone?.invoke() }
    }

    fun saveTrip(trip: TripScheduleEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.saveTrip(trip, actor); onDone?.invoke() }
    }

    fun deleteTrip(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.deleteTrip(id, actor); onDone?.invoke() }
    }

    fun savePrintingOrder(order: PrintingOrderEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.savePrintingOrder(order, actor); onDone?.invoke() }
    }

    fun deletePrintingOrder(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.deletePrintingOrder(id, actor); onDone?.invoke() }
    }

    fun saveChecklistItem(item: EventChecklistEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.saveChecklistItem(item, actor); onDone?.invoke() }
    }

    fun deleteChecklistItem(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch { repository.deleteChecklistItem(id, actor); onDone?.invoke() }
    }

    fun loadChecklistTemplatePack(eventId: String, pack: ChecklistTemplatePack, actor: String, onDone: ((Int) -> Unit)? = null) {
        viewModelScope.launch {
            val count = repository.loadChecklistTemplatePack(eventId, pack, actor)
            onDone?.invoke(count)
        }
    }

    fun syncToEventFinance(eventId: String, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            val summary = state.value.financeSummaryForEvent(eventId)
            val msg = repository.syncLogisticsTotalsToFinance(summary, actor)
            onDone?.invoke(msg)
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
