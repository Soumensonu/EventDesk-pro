package com.example.feature.passes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.ops.Batch5Repository
import com.example.core.database.ops.FuelTripLogEntity
import com.example.core.database.ops.GuestPassEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Batch5DataState(
    val isReady: Boolean = false,
    val fuelLogs: List<FuelTripLogEntity> = emptyList(),
    val guestPasses: List<GuestPassEntity> = emptyList()
) {
    fun fuelLogsForEvent(eventId: String): List<FuelTripLogEntity> =
        fuelLogs.filter { it.eventId == eventId }

    fun passesForEvent(eventId: String): List<GuestPassEntity> =
        guestPasses.filter { it.eventId == eventId }

    fun checkedInCount(eventId: String): Int =
        guestPasses.count { it.eventId == eventId && it.isCheckedIn }

    val totalFuelConsumedLiters: Double
        get() = fuelLogs.sumOf { it.netFuelLiters }

    val totalEstimatedFuelCost: Double
        get() = fuelLogs.sumOf { it.estimatedCost ?: 0.0 }
}

class Batch5ViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = Batch5Repository(application.applicationContext)
    private val ready = MutableStateFlow(false)

    val state: StateFlow<Batch5DataState> = combine(
        ready,
        repository.allFuelLogs,
        repository.allGuestPasses
    ) { isReady, fuel, passes ->
        Batch5DataState(
            isReady = isReady,
            fuelLogs = fuel,
            guestPasses = passes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = Batch5DataState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            ready.value = true
        }
    }

    fun saveFuelLog(log: FuelTripLogEntity, actor: String, onDone: (FuelTripLogEntity) -> Unit = {}) {
        viewModelScope.launch {
            val saved = repository.saveFuelLog(log, actor)
            onDone(saved)
        }
    }

    fun deleteFuelLog(logId: String, actor: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteFuelLog(logId, actor)
            onDone()
        }
    }

    fun saveGuestPass(pass: GuestPassEntity, actor: String, onDone: (GuestPassEntity) -> Unit = {}) {
        viewModelScope.launch {
            val saved = repository.saveGuestPass(pass, actor)
            onDone(saved)
        }
    }

    fun batchAddPasses(
        eventId: String,
        rawNames: String,
        tier: String,
        tableOrZone: String?,
        actor: String,
        onDone: (Int) -> Unit
    ) {
        viewModelScope.launch {
            val count = repository.batchAddPasses(eventId, rawNames, tier, tableOrZone, actor)
            onDone(count)
        }
    }

    fun toggleCheckIn(passId: String, checkedIn: Boolean, actor: String) {
        viewModelScope.launch {
            repository.toggleCheckIn(passId, checkedIn, actor)
        }
    }

    fun checkInByToken(token: String, actor: String, onResult: (GuestPassEntity?) -> Unit) {
        viewModelScope.launch {
            val matched = repository.checkInByToken(token, actor)
            onResult(matched)
        }
    }

    fun deleteGuestPass(passId: String, actor: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteGuestPass(passId, actor)
            onDone()
        }
    }
}
