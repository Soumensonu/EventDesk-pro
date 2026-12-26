package com.example.feature.maintenance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.ops.ClientProfileEntity
import com.example.core.database.ops.MaintenanceRecordEntity
import com.example.core.database.ops.OpsRepository
import com.example.core.database.ops.VehicleComplianceEntity
import com.example.core.types.EventRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OpsDataState(
    val isReady: Boolean = false,
    val maintenanceRecords: List<MaintenanceRecordEntity> = emptyList(),
    val vehicleCompliance: List<VehicleComplianceEntity> = emptyList(),
    val clientProfiles: List<ClientProfileEntity> = emptyList()
) {
    val inServiceCount: Int
        get() = maintenanceRecords.count { it.status == MaintenanceStatus.IN_SERVICE.name }

    val totalSpentThisMonth: Double
        get() = maintenanceRecords
            .filter { it.status == MaintenanceStatus.COMPLETED.name && isInCurrentMonth(it.completedDate ?: it.sentDate) }
            .sumOf { it.actualCost }

    fun complianceAlerts(nowMs: Long = System.currentTimeMillis()): List<VehicleComplianceEntity> =
        vehicleCompliance.filter {
            expiryUrgency(it.expiryDate, it.reminderDaysBefore, nowMs) != ExpiryUrgency.VALID
        }.sortedBy { it.expiryDate }

    fun complianceAlertCount(nowMs: Long = System.currentTimeMillis()): Int =
        complianceAlerts(nowMs).size

    fun dueSoonMaintenanceCount(nowMs: Long = System.currentTimeMillis()): Int =
        maintenanceRecords.count {
            it.status == MaintenanceStatus.IN_SERVICE.name &&
                it.expectedReturnDate != null &&
                daysUntilEpoch(it.expectedReturnDate, nowMs) <= 2
        }
}

class OpsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = OpsRepository(application.applicationContext)
    private val ready = MutableStateFlow(false)

    val state: StateFlow<OpsDataState> = combine(
        ready,
        repository.maintenanceRecords,
        repository.vehicleCompliance,
        repository.clientProfiles
    ) { isReady, maintenance, compliance, clients ->
        OpsDataState(
            isReady = isReady,
            maintenanceRecords = maintenance,
            vehicleCompliance = compliance,
            clientProfiles = clients
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OpsDataState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            ready.value = true
        }
    }

    fun saveMaintenanceRecord(
        record: MaintenanceRecordEntity,
        isOwner: Boolean,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.saveMaintenanceRecord(record, isOwner, actor)
            onDone?.invoke()
        }
    }

    fun markMaintenanceCompleted(
        recordId: String,
        actualCost: Double,
        billPhotoUri: String?,
        completionNote: String,
        isOwner: Boolean,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.markMaintenanceCompleted(recordId, actualCost, billPhotoUri, completionNote, isOwner, actor)
            onDone?.invoke()
        }
    }

    fun deleteMaintenanceRecord(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteMaintenanceRecord(id, actor)
            onDone?.invoke()
        }
    }

    fun saveVehicleCompliance(entity: VehicleComplianceEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveVehicleCompliance(entity, actor)
            onDone?.invoke()
        }
    }

    fun deleteVehicleCompliance(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteVehicleCompliance(id, actor)
            onDone?.invoke()
        }
    }

    fun saveClientProfile(client: ClientProfileEntity, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveClientProfile(client, actor)
            onDone?.invoke()
        }
    }

    fun deleteClientProfile(id: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteClientProfile(id, actor)
            onDone?.invoke()
        }
    }

    fun syncClientsFromEvents(events: List<EventRecord>, actor: String) {
        viewModelScope.launch {
            repository.syncClientsFromEventRecords(events, actor)
        }
    }
}
