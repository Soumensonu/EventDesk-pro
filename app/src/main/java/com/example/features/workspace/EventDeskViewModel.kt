package com.example.features.workspace

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.db.EventDeskRepository
import com.example.core.db.SeedData
import com.example.core.db.UserPreferences
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizationEngine
import com.example.core.i18n.LocalizedStrings
import com.example.core.sync.SyncTransportType
import com.example.core.types.AppRole
import com.example.core.types.AppScreen
import com.example.core.types.AuditLogItem
import com.example.core.types.BottomNavDestination
import com.example.core.types.BusinessModuleConfig
import com.example.core.types.EventRecord
import com.example.core.types.EventStatus
import com.example.core.types.MasterLibraryItem
import com.example.core.types.ModuleId
import com.example.core.types.PettyCashEntry
import com.example.core.types.SubEvent
import com.example.core.types.SyncOutboxItem
import com.example.core.types.SyncStatus
import com.example.core.types.TeamMember
import com.example.core.types.UrgentActionItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EventDeskUiState(
    val isReady: Boolean = false,
    val prefs: UserPreferences = UserPreferences(),
    val strings: LocalizedStrings = LocalizationEngine.strings(AppLanguage.ENGLISH),
    val currentScreen: AppScreen = AppScreen.SPLASH,
    val activeBottomTab: BottomNavDestination = BottomNavDestination.HOME,
    val selectedEventFilter: EventStatus = EventStatus.ONGOING,
    val selectedEventId: String? = null,
    val events: List<EventRecord> = emptyList(),
    val businessModules: List<BusinessModuleConfig> = emptyList(),
    val pettyCash: List<PettyCashEntry> = emptyList(),
    val teamMembers: List<TeamMember> = emptyList(),
    val masterLibrary: List<MasterLibraryItem> = emptyList(),
    val syncOutbox: List<SyncOutboxItem> = emptyList(),
    val auditLogs: List<AuditLogItem> = emptyList(),
    val showWorkspaceSheet: Boolean = false,
    val showCalculatorModal: Boolean = false,
    val showCreateEventSheet: Boolean = false,
    val editingEventId: String? = null,
    val returnFromRecipeScreen: AppScreen = AppScreen.SETTINGS,
    val toastMessage: String? = null
) {
    val activeRole: AppRole get() = prefs.activeRole
    val isOwner: Boolean get() = prefs.activeRole.isOwner
    val enabledGlobalModules: Set<ModuleId>
        get() = businessModules.filter { it.isEnabled }.map { it.moduleId }.toSet()

    val selectedEvent: EventRecord?
        get() = events.firstOrNull { it.id == selectedEventId }

    val pendingOutboxCount: Int
        get() = syncOutbox.count { it.status == SyncStatus.PENDING }

    val totalBudget: Long get() = events.sumOf { it.totalBudget }
    val totalCollected: Long get() = events.sumOf { it.amountCollected }
    val totalClientDues: Long get() = (totalBudget - totalCollected).coerceAtLeast(0L)
    val totalVendorPayables: Long get() = events.sumOf { it.vendorPayable }
    val collectionRatio: Float
        get() = if (totalBudget <= 0L) 0f else (totalCollected.toFloat() / totalBudget.toFloat()).coerceIn(0f, 1f)

    val pendingApprovalsCount: Int
        get() = pettyCash.count { !it.isCredit && !it.approved }

    val urgentActions: List<UrgentActionItem>
        get() = buildList {
            if (events.isNotEmpty()) {
                add(UrgentActionItem("return_due", "Return Deadline", 2, "AMBER"))
            }
            if (pendingApprovalsCount > 0) {
                add(UrgentActionItem("petty_approvals", "Petty Cash Approvals", pendingApprovalsCount, "GOLD"))
            }
            if (enabledGlobalModules.contains(ModuleId.GODOWN_STOCK)) {
                add(UrgentActionItem("stock_clash", "Stock Clash", 1, "CRIMSON"))
            }
        }

    val supervisorAssignedEvent: EventRecord?
        get() {
            val member = teamMembers.firstOrNull { it.role == activeRole }
            return events.firstOrNull { it.id == member?.assignedEventId }
                ?: events.firstOrNull { it.status == EventStatus.ONGOING }
                ?: events.firstOrNull()
        }

    val supervisorPettyCashEntries: List<PettyCashEntry>
        get() = pettyCash.filter { it.supervisorRole == activeRole }

    val supervisorReceivedTotal: Long
        get() = supervisorPettyCashEntries.filter { it.isCredit }.sumOf { it.amount }

    val supervisorSpentTotal: Long
        get() = supervisorPettyCashEntries.filter { !it.isCredit }.sumOf { it.amount }

    val supervisorBalance: Long
        get() = supervisorReceivedTotal - supervisorSpentTotal

    val activeWorkspaceCode: String
        get() = when (activeRole) {
            AppRole.OWNER -> SeedData.OWNER_BUSINESS_ID
            else -> teamMembers.firstOrNull { it.role == activeRole }?.accessCode ?: "SUB-ID"
        }
}

private data class NavUiState(
    val currentScreen: AppScreen = AppScreen.SPLASH,
    val activeBottomTab: BottomNavDestination = BottomNavDestination.HOME,
    val selectedEventFilter: EventStatus = EventStatus.ONGOING,
    val selectedEventId: String? = null,
    val showWorkspaceSheet: Boolean = false,
    val showCalculatorModal: Boolean = false,
    val showCreateEventSheet: Boolean = false,
    val editingEventId: String? = null,
    val returnFromRecipeScreen: AppScreen = AppScreen.SETTINGS,
    val toastMessage: String? = null
)

private data class RepoDataBundle(
    val events: List<EventRecord>,
    val modules: List<BusinessModuleConfig>,
    val pettyCash: List<PettyCashEntry>,
    val team: List<TeamMember>,
    val library: List<MasterLibraryItem>,
    val outbox: List<SyncOutboxItem>,
    val audits: List<AuditLogItem>
)

class EventDeskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = EventDeskRepository(application.applicationContext)
    private val navState = MutableStateFlow(NavUiState())
    private val seeded = MutableStateFlow(false)

    private val dataBundleFlow = combine(
        repository.events,
        repository.businessModules,
        repository.pettyCash,
        repository.teamMembers,
        repository.masterLibrary
    ) { events, modules, cash, team, library ->
        RepoDataBundle(events, modules, cash, team, library, emptyList(), emptyList())
    }.combine(
        combine(repository.syncOutbox, repository.auditLogs) { outbox, audits -> outbox to audits }
    ) { bundle, (outbox, audits) ->
        bundle.copy(outbox = outbox, audits = audits)
    }

    val uiState: StateFlow<EventDeskUiState> = combine(
        seeded,
        repository.preferences,
        navState,
        dataBundleFlow
    ) { isReady, prefs, nav, data ->
        EventDeskUiState(
            isReady = isReady,
            prefs = prefs,
            strings = LocalizationEngine.strings(prefs.uiLanguage),
            currentScreen = nav.currentScreen,
            activeBottomTab = nav.activeBottomTab,
            selectedEventFilter = nav.selectedEventFilter,
            selectedEventId = nav.selectedEventId,
            events = data.events,
            businessModules = data.modules,
            pettyCash = data.pettyCash,
            teamMembers = data.team,
            masterLibrary = data.library,
            syncOutbox = data.outbox,
            auditLogs = data.audits,
            showWorkspaceSheet = nav.showWorkspaceSheet,
            showCalculatorModal = nav.showCalculatorModal,
            showCreateEventSheet = nav.showCreateEventSheet,
            editingEventId = nav.editingEventId,
            toastMessage = nav.toastMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EventDeskUiState()
    )

    private val _splashCompleted = MutableStateFlow(false)
    val splashCompleted: StateFlow<Boolean> = _splashCompleted.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            seeded.value = true
        }
    }

    fun finishSplash() {
        if (!_splashCompleted.value) {
            _splashCompleted.value = true
            navState.value = navState.value.copy(currentScreen = AppScreen.MAIN_SHELL)
        }
    }

    fun selectBottomTab(tab: BottomNavDestination) {
        navState.value = navState.value.copy(
            currentScreen = AppScreen.MAIN_SHELL,
            activeBottomTab = tab
        )
    }

    fun selectEventFilter(status: EventStatus) {
        navState.value = navState.value.copy(selectedEventFilter = status)
    }

    fun openEventWorkspace(eventId: String) {
        navState.value = navState.value.copy(
            currentScreen = AppScreen.EVENT_WORKSPACE,
            selectedEventId = eventId
        )
    }

    fun openModuleStudio() {
        navState.value = navState.value.copy(currentScreen = AppScreen.MODULE_STUDIO)
    }

    fun openSettings() {
        navState.value = navState.value.copy(currentScreen = AppScreen.SETTINGS)
    }

    fun openRecipeStudio(from: AppScreen) {
        navState.value = navState.value.copy(
            currentScreen = AppScreen.RECIPE_STUDIO,
            returnFromRecipeScreen = from
        )
    }

    fun closeRecipeStudio() {
        navState.value = navState.value.copy(
            currentScreen = navState.value.returnFromRecipeScreen
        )
    }

    fun navigateBackToMain() {
        navState.value = navState.value.copy(currentScreen = AppScreen.MAIN_SHELL)
    }

    fun setWorkspaceSheetVisible(visible: Boolean) {
        navState.value = navState.value.copy(showWorkspaceSheet = visible)
    }

    fun setCalculatorVisible(visible: Boolean) {
        navState.value = navState.value.copy(showCalculatorModal = visible)
    }

    fun openCreateEventSheet(editingId: String? = null) {
        navState.value = navState.value.copy(
            showCreateEventSheet = true,
            editingEventId = editingId
        )
    }

    fun closeCreateEventSheet() {
        navState.value = navState.value.copy(
            showCreateEventSheet = false,
            editingEventId = null
        )
    }

    fun clearToast() {
        navState.value = navState.value.copy(toastMessage = null)
    }

    fun showToast(message: String) {
        navState.value = navState.value.copy(toastMessage = message)
    }

    fun toggleTheme() {
        viewModelScope.launch {
            repository.setDarkTheme(!uiState.value.prefs.isDarkTheme)
        }
    }

    fun togglePrivacyEye() {
        viewModelScope.launch {
            repository.setPrivacyMasked(!uiState.value.prefs.privacyMasked)
        }
    }

    fun toggleOwnerFieldMode() {
        viewModelScope.launch {
            val next = !uiState.value.prefs.ownerFieldMode
            repository.setOwnerFieldMode(next)
            showToast(if (next) "Owner switched to Field Mode (auto-approved)" else "Owner switched to Manager Mode")
        }
    }

    fun switchRole(role: AppRole) {
        viewModelScope.launch {
            repository.setActiveRole(role)
            navState.value = navState.value.copy(
                showWorkspaceSheet = false,
                currentScreen = AppScreen.MAIN_SHELL,
                activeBottomTab = BottomNavDestination.HOME,
                toastMessage = if (role.isOwner) {
                    "Entered Owner Control Room (${SeedData.OWNER_BUSINESS_ID})"
                } else {
                    "Switched to ${role.title} (privacy locked)"
                }
            )
        }
    }

    fun setUiLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setUiLanguage(language)
            showToast("App language: ${language.nativeName}")
        }
    }

    fun setShareLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setShareLanguage(language)
            showToast("Share / WhatsApp language: ${language.nativeName}")
        }
    }

    fun toggleBusinessModule(moduleId: ModuleId, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleBusinessModule(moduleId, enabled, uiState.value.activeWorkspaceCode)
            showToast(
                if (enabled) "${moduleId.shortLabel} enabled globally"
                else "${moduleId.shortLabel} hidden — data preserved"
            )
        }
    }

    fun toggleEventModule(eventId: String, moduleId: ModuleId, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleEventModule(eventId, moduleId, enabled, uiState.value.activeWorkspaceCode)
        }
    }

    fun toggleSubFeature(eventId: String, key: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleSubFeature(eventId, key, enabled, uiState.value.activeWorkspaceCode)
        }
    }

    fun toggleChecklistItem(eventId: String, itemId: String) {
        viewModelScope.launch {
            repository.toggleChecklistItem(eventId, itemId, uiState.value.activeWorkspaceCode)
        }
    }

    fun addChecklistItem(eventId: String, title: String, moduleId: ModuleId) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addChecklistItem(eventId, title, moduleId, uiState.value.activeWorkspaceCode)
        }
    }

    fun saveOrCreateEvent(
        editingId: String?,
        title: String,
        categoryId: String,
        categoryLabel: String,
        clientName: String,
        clientPhone: String,
        venue: String,
        startDate: String,
        endDate: String,
        guestCount: Int,
        totalBudget: Long,
        enabledModules: List<ModuleId>,
        subEvents: List<SubEvent>
    ) {
        viewModelScope.launch {
            val actor = uiState.value.activeWorkspaceCode
            if (editingId == null) {
                val created = repository.createNewEvent(
                    title = title,
                    categoryId = categoryId,
                    categoryLabel = categoryLabel,
                    clientName = clientName,
                    clientPhone = clientPhone,
                    venue = venue,
                    startDate = startDate,
                    endDate = endDate,
                    guestCount = guestCount,
                    totalBudget = totalBudget,
                    enabledModules = enabledModules,
                    subEvents = subEvents,
                    actor = actor
                )
                navState.value = navState.value.copy(
                    showCreateEventSheet = false,
                    editingEventId = null,
                    currentScreen = AppScreen.EVENT_WORKSPACE,
                    selectedEventId = created.id,
                    toastMessage = "Created ${created.title}"
                )
            } else {
                val existing = uiState.value.events.firstOrNull { it.id == editingId } ?: return@launch
                repository.saveEvent(
                    existing.copy(
                        title = title.trim().ifBlank { existing.title },
                        categoryId = categoryId,
                        categoryLabel = categoryLabel,
                        clientName = clientName.trim().ifBlank { existing.clientName },
                        clientPhone = clientPhone.trim().ifBlank { existing.clientPhone },
                        venue = venue.trim().ifBlank { existing.venue },
                        startDate = startDate.trim().ifBlank { existing.startDate },
                        endDate = endDate.trim().ifBlank { existing.endDate },
                        guestCount = guestCount.coerceAtLeast(10),
                        totalBudget = totalBudget.coerceAtLeast(0L),
                        enabledModules = enabledModules.ifEmpty { listOf(ModuleId.CATERING) },
                        subEvents = subEvents
                    ),
                    actor
                )
                navState.value = navState.value.copy(
                    showCreateEventSheet = false,
                    editingEventId = null,
                    toastMessage = "Updated event scope & details"
                )
            }
        }
    }

    fun uploadPettyCashBill(title: String, amount: Long, eventId: String?) {
        val targetEventId = eventId ?: uiState.value.supervisorAssignedEvent?.id ?: return
        viewModelScope.launch {
            val autoApprove = uiState.value.isOwner && uiState.value.prefs.ownerFieldMode
            repository.addPettyCashBill(
                eventId = targetEventId,
                role = uiState.value.activeRole,
                title = title,
                amount = amount,
                autoApprove = autoApprove,
                actor = uiState.value.activeWorkspaceCode
            )
            showToast(if (autoApprove) "Bill saved & auto-approved" else "Bill submitted for Owner approval")
        }
    }

    fun approvePettyCash(entryId: String) {
        viewModelScope.launch {
            repository.approvePettyCash(entryId, uiState.value.activeWorkspaceCode)
            showToast("Petty cash bill approved")
        }
    }

    fun rejectPettyCash(entryId: String) {
        viewModelScope.launch {
            repository.rejectPettyCash(entryId, uiState.value.activeWorkspaceCode)
            showToast("Petty cash bill rejected")
        }
    }

    fun addMasterLibraryItem(type: String, name: String, subtitle: String, modulesCsv: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addLibraryItem(type, name, subtitle, modulesCsv)
            showToast("Added template: $name")
        }
    }

    fun resetMasterLibrary() {
        viewModelScope.launch {
            repository.resetMasterLibraryToDefaults()
            showToast("Master Library restored to defaults")
        }
    }

    fun addTeamMember(
        name: String,
        role: AppRole,
        phone: String,
        isTemporary: Boolean,
        assignedEventId: String?
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addTeamMember(name, role, phone, isTemporary, assignedEventId)
            showToast(if (isTemporary) "48h temp event code issued" else "Staff Sub-ID generated")
        }
    }

    fun triggerSync(type: SyncTransportType) {
        viewModelScope.launch {
            val result = repository.runSyncTransport(type)
            showToast(result.message)
        }
    }
}
