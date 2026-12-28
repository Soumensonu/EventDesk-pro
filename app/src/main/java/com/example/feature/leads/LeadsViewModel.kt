package com.example.feature.leads

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.crm.LeadEntity
import com.example.core.database.crm.LeadRepository
import com.example.core.database.crm.QuotePackageEntity
import com.example.core.types.ModuleId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LeadsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LeadRepository(application.applicationContext)
    private val ready = MutableStateFlow(false)
    private val todayIso = LeadDateUtils.todayIso()

    val state: StateFlow<LeadsDataState> = combine(
        ready,
        repository.allLeads,
        repository.allPackages,
        repository.stageCounts,
        repository.overdueFollowUps(todayIso)
    ) { isReady, leads, packages, counts, overdue ->
        LeadsDataState(
            isReady = isReady,
            leads = leads,
            quotePackages = packages,
            stageCounts = counts.associate { it.stage to it.count },
            overdueFollowUps = overdue
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LeadsDataState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            ready.value = true
        }
    }

    fun saveLead(lead: LeadEntity, actor: String, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            val id = repository.saveLead(lead, actor)
            onDone?.invoke(id)
        }
    }

    fun updateStage(leadId: String, nextStage: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.updateLeadStage(leadId, nextStage, actor)
            onDone?.invoke()
        }
    }

    fun deleteLead(leadId: String, actor: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteLead(leadId, actor)
            onDone?.invoke()
        }
    }

    fun saveQuotePackages(
        leadId: String,
        packages: List<QuotePackageEntity>,
        markQuoteSentIfNew: Boolean,
        actor: String,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.saveQuotePackages(leadId, packages, markQuoteSentIfNew, actor)
            onDone?.invoke()
        }
    }

    fun convertLeadToEvent(
        leadId: String,
        selectedTierPackage: QuotePackageEntity?,
        enabledGlobalModules: Set<ModuleId>,
        actor: String,
        onDone: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val eventId = repository.convertLeadToEvent(
                leadId = leadId,
                selectedTierPackage = selectedTierPackage,
                enabledGlobalModules = enabledGlobalModules,
                actor = actor
            )
            onDone(eventId)
        }
    }
}
