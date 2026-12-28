package com.example.core.database.crm

import android.content.Context
import androidx.room.withTransaction
import com.example.core.database.ops.ClientProfileEntity
import com.example.core.database.ops.OpsRepository
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.EventEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.EventStatus
import com.example.core.types.ModuleId
import com.example.core.types.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

class LeadRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val leadDao = db.leadDao()
    private val eventDao = db.eventDao()
    private val clientDao = db.clientProfileDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val allLeads: Flow<List<LeadEntity>> = leadDao.observeAllLeads()
    val allPackages: Flow<List<QuotePackageEntity>> = leadDao.observeAllPackages()
    val stageCounts: Flow<List<LeadStageCount>> = leadDao.observeStageCounts()

    fun overdueFollowUps(todayIso: String): Flow<List<LeadEntity>> =
        leadDao.observeOverdueFollowUps(todayIso)

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (leadDao.countLeadsAll() == 0) {
            leadDao.upsertLeadsAll(LeadSeedData.starterLeads(now))
            if (leadDao.countPackagesAll() == 0) {
                leadDao.upsertPackagesAll(LeadSeedData.starterPackages(now))
            }
        }
    }

    suspend fun saveLead(lead: LeadEntity, actor: String): String {
        val now = System.currentTimeMillis()
        val id = lead.id.ifBlank { "lead_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (lead.id.isNotBlank()) leadDao.getLeadById(lead.id) else null
        val normalized = lead.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            clientName = lead.clientName.trim(),
            phone = lead.phone.trim(),
            venue = lead.venue.trim(),
            notes = lead.notes.trim()
        )
        leadDao.upsertLead(normalized)
        enqueueAndAudit(
            entityType = "LEAD",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "${normalized.clientName} (${normalized.eventType}, ${normalized.stage})",
            actor = actor
        )
        return id
    }

    suspend fun updateLeadStage(leadId: String, nextStage: String, actor: String) {
        val existing = leadDao.getLeadById(leadId) ?: return
        val now = System.currentTimeMillis()
        leadDao.upsertLead(
            existing.copy(
                stage = nextStage,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        enqueueAndAudit("LEAD", leadId, "STAGE", "${existing.clientName} → $nextStage", actor)
    }

    suspend fun deleteLead(leadId: String, actor: String) {
        val existing = leadDao.getLeadById(leadId) ?: return
        val now = System.currentTimeMillis()
        db.withTransaction {
            leadDao.softDeleteLead(leadId, now, actor)
            leadDao.softDeletePackagesForLead(leadId, now, actor)
        }
        enqueueAndAudit("LEAD", leadId, "DELETE", "Deleted lead ${existing.clientName}", actor)
    }

    suspend fun saveQuotePackages(
        leadId: String,
        packages: List<QuotePackageEntity>,
        markQuoteSentIfNew: Boolean,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existingLead = leadDao.getLeadById(leadId)
            val normalized = packages.map { pkg ->
                pkg.copy(
                    id = pkg.id.ifBlank { "qpkg_${leadId.takeLast(6)}_${pkg.tierName.lowercase(Locale.US)}" },
                    workspaceId = pkg.workspaceId.ifBlank { SeedData.OWNER_WORKSPACE_ID },
                    ownerBusinessId = pkg.ownerBusinessId.ifBlank { SeedData.OWNER_BUSINESS_ID },
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name,
                    isDeleted = false,
                    leadId = leadId,
                    includedSummary = pkg.includedSummary.trim()
                )
            }
            leadDao.upsertPackagesAll(normalized)
            val selectedPkg = normalized.firstOrNull { it.isSelected }
            if (existingLead != null) {
                val nextStage = if (markQuoteSentIfNew && existingLead.stage == "New Inquiry") {
                    "Quote Sent"
                } else existingLead.stage
                val nextBudget = selectedPkg?.totalPackageAmount?.takeIf { it > 0.0 }
                    ?: existingLead.estimatedBudget
                leadDao.upsertLead(
                    existingLead.copy(
                        stage = nextStage,
                        estimatedBudget = nextBudget,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            }
        }
        enqueueAndAudit("QUOTE_PACKAGE", leadId, "UPSERT", "Saved ${packages.size}-tier quote packages", actor)
    }

    /**
     * 1-Tap transactional conversion: creates a real Event, auto-creates/links Client profile,
     * marks the chosen package (if provided), links convertedEventId, and marks Lead Confirmed.
     */
    suspend fun convertLeadToEvent(
        leadId: String,
        selectedTierPackage: QuotePackageEntity?,
        enabledGlobalModules: Set<ModuleId>,
        actor: String
    ): String? {
        val now = System.currentTimeMillis()
        var createdEventId: String? = null
        db.withTransaction {
            val lead = leadDao.getLeadById(leadId) ?: return@withTransaction
            if (!lead.convertedEventId.isNullOrBlank()) {
                createdEventId = lead.convertedEventId
                return@withTransaction
            }

            val allPkgs = leadDao.getPackagesForLead(leadId)
            val chosenPkg = selectedTierPackage
                ?: allPkgs.firstOrNull { it.isSelected }
                ?: allPkgs.maxByOrNull { it.totalPackageAmount }

            if (chosenPkg != null) {
                val updatedPkgs = allPkgs.map { p ->
                    p.copy(
                        isSelected = p.id == chosenPkg.id,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name
                    )
                }
                if (updatedPkgs.isNotEmpty()) {
                    leadDao.upsertPackagesAll(updatedPkgs)
                }
            }

            val eventId = "evt_${UUID.randomUUID().toString().take(8)}"
            val dateLabel = formatIsoToEventDate(lead.preferredDate)
            val budgetLong = (
                chosenPkg?.totalPackageAmount?.takeIf { it > 0.0 }
                    ?: lead.estimatedBudget?.takeIf { it > 0.0 }
                    ?: 0.0
                ).roundToLong()

            val modules = enabledGlobalModules.toList().ifEmpty { ModuleId.entries }
            val noteLines = buildString {
                if (chosenPkg != null) {
                    append("Selected Package: ${chosenPkg.tierName}")
                    if (chosenPkg.perPlateRate != null && chosenPkg.perPlateRate > 0.0) {
                        append(" (₹${chosenPkg.perPlateRate.roundToLong()}/plate)")
                    }
                    append("\n")
                    if (chosenPkg.includedSummary.isNotBlank()) {
                        append(chosenPkg.includedSummary.trim())
                        append("\n")
                    }
                }
                if (lead.notes.isNotBlank()) {
                    append(lead.notes.trim())
                }
            }.trim()

            val categoryId = when (lead.eventType) {
                "Wedding", "Reception" -> "cat_wedding"
                "Corporate" -> "cat_corporate"
                "Birthday" -> "cat_birthday"
                else -> "cat_custom"
            }

            val eventEntity = EventEntity(
                id = eventId,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                title = "${lead.clientName} ${lead.eventType}".trim(),
                categoryId = categoryId,
                categoryLabel = lead.eventType,
                clientName = lead.clientName,
                clientPhone = lead.phone,
                venue = lead.venue.ifBlank { "Venue TBD" },
                startDate = dateLabel,
                endDate = dateLabel,
                guestCount = (lead.guestCount ?: 150).coerceAtLeast(1),
                status = EventStatus.UPCOMING.name,
                totalBudget = budgetLong,
                amountCollected = 0L,
                vendorPayable = 0L,
                progressPercent = 0.05f,
                bannerKey = if (lead.eventType.equals("Corporate", true)) "corporate" else "wedding",
                enabledModulesCsv = modules.joinToString(",") { it.name },
                subEventsJson = SeedData.encodeSubEvents(emptyList()),
                checklistJson = SeedData.encodeChecklist(emptyList()),
                subFeatureOverridesJson = SeedData.encodeOverrides(emptyMap()),
                notes = noteLines
            )
            eventDao.upsert(eventEntity)

            // Auto-create or link Client Profile if phone/name doesn't exist
            val existingClients = clientDao.getAll()
            val normPhone = OpsRepository.normalizePhone(lead.phone)
            val existingMatch = existingClients.firstOrNull { c ->
                (normPhone.isNotBlank() && OpsRepository.normalizePhone(c.phone) == normPhone) ||
                    c.clientName.trim().equals(lead.clientName.trim(), ignoreCase = true)
            }
            if (existingMatch == null) {
                clientDao.upsert(
                    ClientProfileEntity(
                        id = "cli_${UUID.randomUUID().toString().take(8)}",
                        workspaceId = SeedData.OWNER_WORKSPACE_ID,
                        ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name,
                        isDeleted = false,
                        clientName = lead.clientName,
                        phone = lead.phone,
                        address = lead.venue,
                        preferencesNote = lead.notes,
                        tags = if (lead.eventType.equals("Corporate", true)) "CORPORATE" else "FAMILY",
                        totalEventsCount = 1,
                        totalBilledAmount = budgetLong.toDouble(),
                        lastEventDate = now
                    )
                )
            } else {
                clientDao.upsert(
                    existingMatch.copy(
                        totalEventsCount = existingMatch.totalEventsCount + 1,
                        totalBilledAmount = existingMatch.totalBilledAmount + budgetLong.toDouble(),
                        lastEventDate = now,
                        updatedAt = now,
                        updatedBy = actor,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            }

            // Mark Lead Confirmed and link convertedEventId
            leadDao.upsertLead(
                lead.copy(
                    stage = "Confirmed",
                    convertedEventId = eventId,
                    estimatedBudget = if (budgetLong > 0L) budgetLong.toDouble() else lead.estimatedBudget,
                    updatedAt = now,
                    updatedBy = actor,
                    syncStatus = SyncStatus.PENDING.name
                )
            )

            createdEventId = eventId
        }

        createdEventId?.let { evId ->
            enqueueAndAudit("LEAD", leadId, "CONVERT_TO_EVENT", "Converted lead → Event $evId", actor)
        }
        return createdEventId
    }

    private fun formatIsoToEventDate(iso: String?): String {
        val display = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        if (iso.isNullOrBlank()) return display.format(Date())
        val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) }.getOrNull()
        return if (parsed != null) display.format(parsed) else iso
    }

    private suspend fun enqueueAndAudit(
        entityType: String,
        entityId: String,
        op: String,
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
                operation = op,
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
                action = "$entityType:$op",
                actor = actor,
                details = summary,
                timestamp = now
            )
        )
    }
}
