package com.example.core.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.core.sync.SyncTransportRegistry
import com.example.core.sync.SyncTransportResult
import com.example.core.sync.SyncTransportType
import com.example.core.types.AppRole
import com.example.core.types.AuditLogItem
import com.example.core.types.BusinessModuleConfig
import com.example.core.types.ChecklistItem
import com.example.core.types.EventRecord
import com.example.core.types.EventStatus
import com.example.core.types.MasterLibraryItem
import com.example.core.types.ModuleId
import com.example.core.types.PettyCashEntry
import com.example.core.types.SubEvent
import com.example.core.types.SyncOutboxItem
import com.example.core.types.SyncStatus
import com.example.core.types.TeamMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.eventDeskPrefs: DataStore<Preferences> by preferencesDataStore(name = "eventdesk_prefs")

data class UserPreferences(
    val isDarkTheme: Boolean = true,
    val privacyMasked: Boolean = false,
    val uiLanguage: AppLanguage = AppLanguage.ENGLISH,
    val shareLanguage: AppLanguage = AppLanguage.ENGLISH,
    val activeRole: AppRole = AppRole.OWNER,
    val ownerFieldMode: Boolean = false
)

class EventDeskRepository(private val context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val eventDao = db.eventDao()
    private val moduleDao = db.businessModuleDao()
    private val pettyCashDao = db.pettyCashDao()
    private val teamDao = db.teamMemberDao()
    private val libraryDao = db.masterLibraryDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    private object PrefKeys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val PRIVACY_MASKED = booleanPreferencesKey("privacy_masked")
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val SHARE_LANGUAGE = stringPreferencesKey("share_language")
        val ACTIVE_ROLE = stringPreferencesKey("active_role")
        val OWNER_FIELD_MODE = booleanPreferencesKey("owner_field_mode")
    }

    val preferences: Flow<UserPreferences> = context.eventDeskPrefs.data.map { prefs ->
        UserPreferences(
            isDarkTheme = prefs[PrefKeys.DARK_THEME] ?: true,
            privacyMasked = prefs[PrefKeys.PRIVACY_MASKED] ?: false,
            uiLanguage = runCatching {
                AppLanguage.valueOf(prefs[PrefKeys.UI_LANGUAGE] ?: AppLanguage.ENGLISH.name)
            }.getOrDefault(AppLanguage.ENGLISH),
            shareLanguage = runCatching {
                AppLanguage.valueOf(prefs[PrefKeys.SHARE_LANGUAGE] ?: AppLanguage.ENGLISH.name)
            }.getOrDefault(AppLanguage.ENGLISH),
            activeRole = runCatching {
                AppRole.valueOf(prefs[PrefKeys.ACTIVE_ROLE] ?: AppRole.OWNER.name)
            }.getOrDefault(AppRole.OWNER),
            ownerFieldMode = prefs[PrefKeys.OWNER_FIELD_MODE] ?: false
        )
    }

    val events: Flow<List<EventRecord>> = eventDao.observeActive().map { list ->
        list.map { it.toDomain() }
    }

    val businessModules: Flow<List<BusinessModuleConfig>> = moduleDao.observeAll().map { list ->
        val byId = list.associateBy { runCatching { ModuleId.valueOf(it.moduleId) }.getOrNull() }
        ModuleId.entries.map { moduleId ->
            val entity = byId[moduleId]
            if (entity != null) {
                BusinessModuleConfig(
                    moduleId = moduleId,
                    isEnabled = entity.isEnabled,
                    updatedAt = entity.updatedAt,
                    updatedBy = entity.updatedBy,
                    syncStatus = runCatching { SyncStatus.valueOf(entity.syncStatus) }.getOrDefault(SyncStatus.SYNCED)
                )
            } else {
                BusinessModuleConfig(
                    moduleId = moduleId,
                    isEnabled = true,
                    updatedAt = 0L,
                    updatedBy = SeedData.OWNER_BUSINESS_ID,
                    syncStatus = SyncStatus.SYNCED
                )
            }
        }
    }

    val pettyCash: Flow<List<PettyCashEntry>> = pettyCashDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val teamMembers: Flow<List<TeamMember>> = teamDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val masterLibrary: Flow<List<MasterLibraryItem>> = libraryDao.observeAll().map { list ->
        list.map {
            MasterLibraryItem(
                id = it.id,
                type = it.type,
                name = it.name,
                subtitle = it.subtitle,
                modulesCsv = it.modulesCsv,
                isDefault = it.isDefault,
                updatedAt = it.updatedAt,
                syncStatus = runCatching { SyncStatus.valueOf(it.syncStatus) }.getOrDefault(SyncStatus.SYNCED)
            )
        }
    }

    val syncOutbox: Flow<List<SyncOutboxItem>> = outboxDao.observeRecent().map { list ->
        list.map {
            SyncOutboxItem(
                id = it.id,
                entityType = it.entityType,
                entityId = it.entityId,
                operation = it.operation,
                payloadSummary = it.payloadSummary,
                createdAt = it.createdAt,
                status = runCatching { SyncStatus.valueOf(it.syncStatus) }.getOrDefault(SyncStatus.PENDING)
            )
        }
    }

    val auditLogs: Flow<List<AuditLogItem>> = auditDao.observeRecent().map { list ->
        list.map {
            AuditLogItem(
                id = it.id,
                action = it.action,
                actor = it.actor,
                details = it.details,
                timestamp = it.timestamp
            )
        }
    }

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (eventDao.countAll() == 0) {
            eventDao.upsertAll(SeedData.sampleEvents(now))
            enqueueAndAudit("EVENT", SeedData.EVENT_WEDDING_ID, "SEED", "Seeded 3 Pan-India starter events", "SYSTEM")
        }
        if (moduleDao.countAll() == 0) {
            moduleDao.upsertAll(SeedData.sampleBusinessModules(now))
        }
        if (teamDao.countAll() == 0) {
            teamDao.upsertAll(SeedData.sampleTeamMembers(now))
        }
        if (pettyCashDao.countAll() == 0) {
            pettyCashDao.upsertAll(SeedData.samplePettyCash(now))
        }
        if (libraryDao.countAll() == 0) {
            libraryDao.upsertAll(SeedData.sampleMasterLibrary(now))
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.eventDeskPrefs.edit { it[PrefKeys.DARK_THEME] = isDark }
    }

    suspend fun setPrivacyMasked(masked: Boolean) {
        context.eventDeskPrefs.edit { it[PrefKeys.PRIVACY_MASKED] = masked }
    }

    suspend fun setUiLanguage(lang: AppLanguage) {
        context.eventDeskPrefs.edit { it[PrefKeys.UI_LANGUAGE] = lang.name }
        enqueueAndAudit("SETTINGS", "ui_lang", "UPDATE", "UI language switched to ${lang.englishName}", SeedData.OWNER_BUSINESS_ID)
    }

    suspend fun setShareLanguage(lang: AppLanguage) {
        context.eventDeskPrefs.edit { it[PrefKeys.SHARE_LANGUAGE] = lang.name }
    }

    suspend fun setActiveRole(role: AppRole) {
        context.eventDeskPrefs.edit { it[PrefKeys.ACTIVE_ROLE] = role.name }
        enqueueAndAudit("WORKSPACE", role.name, "SWITCH", "Switched workspace view to ${role.title}", role.name)
    }

    suspend fun setOwnerFieldMode(enabled: Boolean) {
        context.eventDeskPrefs.edit { it[PrefKeys.OWNER_FIELD_MODE] = enabled }
    }

    suspend fun toggleBusinessModule(moduleId: ModuleId, enabled: Boolean, actor: String) {
        val now = System.currentTimeMillis()
        moduleDao.upsert(
            BusinessModuleEntity(
                id = "mod_${moduleId.name.lowercase()}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                moduleId = moduleId.name,
                isEnabled = enabled
            )
        )
        enqueueAndAudit(
            "BUSINESS_MODULE",
            moduleId.name,
            if (enabled) "ENABLE" else "HIDE",
            "${moduleId.displayName} ${if (enabled) "enabled" else "hidden (data preserved)"}",
            actor
        )
    }

    suspend fun saveEvent(record: EventRecord, actor: String) {
        val now = System.currentTimeMillis()
        val updated = record.copy(
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING
        )
        eventDao.upsert(updated.toEntity())
        enqueueAndAudit("EVENT", updated.id, "UPSERT", "Saved event: ${updated.title}", actor)
    }

    suspend fun createNewEvent(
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
        subEvents: List<SubEvent>,
        actor: String
    ): EventRecord {
        val now = System.currentTimeMillis()
        val bannerKey = when {
            categoryId.contains("corp") -> "corporate"
            categoryId.contains("birth") -> "birthday"
            else -> "wedding"
        }
        val defaultChecklist = enabledModules.take(3).mapIndexed { idx, mod ->
            ChecklistItem(
                id = "chk_${now}_$idx",
                title = "Initial briefing for ${mod.shortLabel}",
                moduleId = mod,
                done = false
            )
        }
        val event = EventRecord(
            id = "evt_${UUID.randomUUID().toString().take(8)}",
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING,
            isDeleted = false,
            title = title.trim(),
            categoryId = categoryId,
            categoryLabel = categoryLabel,
            clientName = clientName.trim().ifBlank { "Private Client" },
            clientPhone = clientPhone.trim().ifBlank { "+91 90000 00000" },
            venue = venue.trim().ifBlank { "TBD Venue" },
            startDate = startDate.trim().ifBlank { "TBD" },
            endDate = endDate.trim().ifBlank { startDate.trim().ifBlank { "TBD" } },
            guestCount = guestCount.coerceAtLeast(10),
            status = EventStatus.UPCOMING,
            totalBudget = totalBudget.coerceAtLeast(0L),
            amountCollected = 0L,
            vendorPayable = 0L,
            progressPercent = 0.08f,
            bannerKey = bannerKey,
            enabledModules = enabledModules.ifEmpty { listOf(ModuleId.CATERING) },
            subEvents = subEvents,
            checklist = defaultChecklist,
            subFeatureOverrides = emptyMap()
        )
        saveEvent(event, actor)
        return event
    }

    suspend fun toggleEventModule(eventId: String, moduleId: ModuleId, enabled: Boolean, actor: String) {
        val existing = eventDao.getById(eventId)?.toDomain() ?: return
        val newList = if (enabled) {
            (existing.enabledModules + moduleId).distinct()
        } else {
            existing.enabledModules.filterNot { it == moduleId }
        }
        saveEvent(existing.copy(enabledModules = newList), actor)
    }

    suspend fun toggleSubFeature(eventId: String, key: String, enabled: Boolean, actor: String) {
        val existing = eventDao.getById(eventId)?.toDomain() ?: return
        val newMap = existing.subFeatureOverrides.toMutableMap().apply { put(key, enabled) }
        saveEvent(existing.copy(subFeatureOverrides = newMap), actor)
    }

    suspend fun toggleChecklistItem(eventId: String, itemId: String, actor: String) {
        val existing = eventDao.getById(eventId)?.toDomain() ?: return
        val newChecklist = existing.checklist.map {
            if (it.id == itemId) it.copy(done = !it.done) else it
        }
        val ratio = if (newChecklist.isEmpty()) existing.progressPercent
        else (newChecklist.count { it.done }.toFloat() / newChecklist.size.toFloat())
        saveEvent(existing.copy(checklist = newChecklist, progressPercent = ratio), actor)
    }

    suspend fun addChecklistItem(eventId: String, title: String, moduleId: ModuleId, actor: String) {
        val existing = eventDao.getById(eventId)?.toDomain() ?: return
        val item = ChecklistItem(
            id = "chk_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            moduleId = moduleId,
            done = false
        )
        saveEvent(existing.copy(checklist = existing.checklist + item), actor)
    }

    suspend fun addPettyCashBill(
        eventId: String,
        role: AppRole,
        title: String,
        amount: Long,
        autoApprove: Boolean,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        val id = "pc_${UUID.randomUUID().toString().take(8)}"
        pettyCashDao.upsert(
            PettyCashEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                eventId = eventId,
                supervisorRole = role.name,
                title = title.trim(),
                amount = amount.coerceAtLeast(1L),
                isCredit = false,
                receiptAttached = true,
                approved = autoApprove,
                createdAtLabel = "Just now"
            )
        )
        enqueueAndAudit("PETTY_CASH", id, "BILL_UPLOAD", "Bill ₹$amount — ${title.trim()}", actor)
    }

    suspend fun approvePettyCash(entryId: String, actor: String) {
        val list = pettyCashDao.observeAll().first()
        val target = list.firstOrNull { it.id == entryId } ?: return
        pettyCashDao.upsert(
            target.copy(
                approved = true,
                updatedAt = System.currentTimeMillis(),
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        enqueueAndAudit("PETTY_CASH", entryId, "APPROVE", "Approved bill: ${target.title}", actor)
    }

    suspend fun rejectPettyCash(entryId: String, actor: String) {
        val list = pettyCashDao.observeAll().first()
        val target = list.firstOrNull { it.id == entryId } ?: return
        pettyCashDao.upsert(
            target.copy(
                isDeleted = true,
                updatedAt = System.currentTimeMillis(),
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        enqueueAndAudit("PETTY_CASH", entryId, "REJECT", "Rejected bill: ${target.title}", actor)
    }

    suspend fun addLibraryItem(type: String, name: String, subtitle: String, modulesCsv: String) {
        val now = System.currentTimeMillis()
        val id = "lib_${UUID.randomUUID().toString().take(8)}"
        libraryDao.upsert(
            MasterLibraryEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = SeedData.OWNER_BUSINESS_ID,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                type = type,
                name = name.trim(),
                subtitle = subtitle.trim().ifBlank { "Custom template" },
                modulesCsv = modulesCsv,
                isDefault = false
            )
        )
        enqueueAndAudit("LIBRARY", id, "CREATE", "Added $type template: ${name.trim()}", SeedData.OWNER_BUSINESS_ID)
    }

    suspend fun resetMasterLibraryToDefaults() {
        libraryDao.clearAll()
        libraryDao.upsertAll(SeedData.sampleMasterLibrary(System.currentTimeMillis()))
        enqueueAndAudit("LIBRARY", "ALL", "RESET", "Reset Master Library to default Pan-India templates", SeedData.OWNER_BUSINESS_ID)
    }

    suspend fun addTeamMember(
        name: String,
        role: AppRole,
        phone: String,
        isTemporary: Boolean,
        assignedEventId: String?
    ) {
        val now = System.currentTimeMillis()
        val id = "tm_${UUID.randomUUID().toString().take(8)}"
        val code = if (isTemporary) {
            "EV-${(1000..9999).random()}"
        } else {
            "EDP-4829-STF${(10..99).random()}"
        }
        teamDao.upsert(
            TeamMemberEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = SeedData.OWNER_BUSINESS_ID,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                name = name.trim(),
                role = role.name,
                accessCode = code,
                phone = phone.trim().ifBlank { "+91 90000 00000" },
                isTemporary = isTemporary,
                assignedEventId = assignedEventId,
                expiresInLabel = if (isTemporary) "Expires in 48h" else "Permanent",
                isActive = true
            )
        )
        enqueueAndAudit("TEAM_SUB_ID", id, "CREATE", "Issued $code for ${name.trim()}", SeedData.OWNER_BUSINESS_ID)
    }

    suspend fun runSyncTransport(type: SyncTransportType): SyncTransportResult {
        val pending = outboxDao.observeRecent().first()
            .filter { it.syncStatus == SyncStatus.PENDING.name }
            .map {
                SyncOutboxItem(
                    id = it.id,
                    entityType = it.entityType,
                    entityId = it.entityId,
                    operation = it.operation,
                    payloadSummary = it.payloadSummary,
                    createdAt = it.createdAt,
                    status = SyncStatus.PENDING
                )
            }
        val transport = SyncTransportRegistry.byType(type)
        val result = transport.pushOutbox(pending, SeedData.OWNER_BUSINESS_ID)
        if (result.success && type == SyncTransportType.WHATSAPP_PACK) {
            outboxDao.markAllSynced()
        }
        enqueueAndAudit("SYNC", type.name, "TRIGGER", result.message, SeedData.OWNER_BUSINESS_ID)
        return result
    }

    private suspend fun enqueueAndAudit(
        entityType: String,
        entityId: String,
        operation: String,
        summary: String,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        outboxDao.enqueue(
            SyncOutboxEntity(
                id = "out_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payloadSummary = summary,
                createdAt = now
            )
        )
        auditDao.insert(
            AuditLogEntity(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false,
                action = "$entityType:$operation",
                actor = actor,
                details = summary,
                timestamp = now
            )
        )
    }
}

private fun EventEntity.toDomain(): EventRecord = EventRecord(
    id = id,
    workspaceId = workspaceId,
    ownerBusinessId = ownerBusinessId,
    updatedAt = updatedAt,
    updatedBy = updatedBy,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.PENDING),
    isDeleted = isDeleted,
    title = title,
    categoryId = categoryId,
    categoryLabel = categoryLabel,
    clientName = clientName,
    clientPhone = clientPhone,
    venue = venue,
    startDate = startDate,
    endDate = endDate,
    guestCount = guestCount,
    status = runCatching { EventStatus.valueOf(status) }.getOrDefault(EventStatus.UPCOMING),
    totalBudget = totalBudget,
    amountCollected = amountCollected,
    vendorPayable = vendorPayable,
    progressPercent = progressPercent,
    bannerKey = bannerKey,
    enabledModules = enabledModulesCsv.split(",")
        .mapNotNull { raw -> runCatching { ModuleId.valueOf(raw.trim()) }.getOrNull() },
    subEvents = SeedData.decodeSubEvents(subEventsJson),
    checklist = SeedData.decodeChecklist(checklistJson),
    subFeatureOverrides = SeedData.decodeOverrides(subFeatureOverridesJson),
    notes = notes
)

private fun EventRecord.toEntity(): EventEntity = EventEntity(
    id = id,
    workspaceId = workspaceId,
    ownerBusinessId = ownerBusinessId,
    updatedAt = updatedAt,
    updatedBy = updatedBy,
    syncStatus = syncStatus.name,
    isDeleted = isDeleted,
    title = title,
    categoryId = categoryId,
    categoryLabel = categoryLabel,
    clientName = clientName,
    clientPhone = clientPhone,
    venue = venue,
    startDate = startDate,
    endDate = endDate,
    guestCount = guestCount,
    status = status.name,
    totalBudget = totalBudget,
    amountCollected = amountCollected,
    vendorPayable = vendorPayable,
    progressPercent = progressPercent,
    bannerKey = bannerKey,
    enabledModulesCsv = enabledModules.joinToString(",") { it.name },
    subEventsJson = SeedData.encodeSubEvents(subEvents),
    checklistJson = SeedData.encodeChecklist(checklist),
    subFeatureOverridesJson = SeedData.encodeOverrides(subFeatureOverrides),
    notes = notes
)

private fun PettyCashEntity.toDomain(): PettyCashEntry = PettyCashEntry(
    id = id,
    workspaceId = workspaceId,
    ownerBusinessId = ownerBusinessId,
    eventId = eventId,
    supervisorRole = runCatching { AppRole.valueOf(supervisorRole) }.getOrDefault(AppRole.KITCHEN_SUPERVISOR),
    title = title,
    amount = amount,
    isCredit = isCredit,
    receiptAttached = receiptAttached,
    approved = approved,
    createdAtLabel = createdAtLabel,
    updatedAt = updatedAt,
    updatedBy = updatedBy,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.PENDING)
)

private fun TeamMemberEntity.toDomain(): TeamMember = TeamMember(
    id = id,
    workspaceId = workspaceId,
    ownerBusinessId = ownerBusinessId,
    name = name,
    role = runCatching { AppRole.valueOf(role) }.getOrDefault(AppRole.KITCHEN_SUPERVISOR),
    accessCode = accessCode,
    phone = phone,
    isTemporary = isTemporary,
    assignedEventId = assignedEventId,
    expiresInLabel = expiresInLabel,
    isActive = isActive,
    updatedAt = updatedAt,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.PENDING)
)
