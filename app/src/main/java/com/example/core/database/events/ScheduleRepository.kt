package com.example.core.database.events

import android.content.Context
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ScheduleRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val scheduleDao = db.scheduleDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val allSubEvents: Flow<List<SubEventEntity>> = scheduleDao.observeAllSubEvents()
    val allCues: Flow<List<TimelineCueEntity>> = scheduleDao.observeAllCues()

    fun observeSubEventsForEvent(eventId: String): Flow<List<SubEventEntity>> =
        scheduleDao.observeSubEventsForEvent(eventId)

    fun observeCuesForEvent(eventId: String): Flow<List<TimelineCueEntity>> =
        scheduleDao.observeCuesForEvent(eventId)

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (scheduleDao.countSubEventsAll() == 0) {
            scheduleDao.upsertSubEvents(starterSubEvents(now))
        }
        if (scheduleDao.countCuesAll() == 0) {
            scheduleDao.upsertCues(starterCues(now))
        }
    }

    suspend fun saveSubEvent(subEvent: SubEventEntity, actor: String): SubEventEntity {
        val now = System.currentTimeMillis()
        val id = subEvent.id.ifBlank { "sub_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (subEvent.id.isNotBlank()) scheduleDao.getSubEventById(subEvent.id) else null
        val normalized = subEvent.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            title = subEvent.title.trim(),
            venueHall = subEvent.venueHall.trim(),
            notes = subEvent.notes.trim()
        )
        scheduleDao.upsertSubEvent(normalized)
        enqueueAndAudit(
            entityType = "SUB_EVENT",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "${normalized.title} (${normalized.eventDate})",
            actor = actor
        )
        return normalized
    }

    suspend fun deleteSubEvent(subEventId: String, actor: String) {
        val existing = scheduleDao.getSubEventById(subEventId) ?: return
        val now = System.currentTimeMillis()
        scheduleDao.softDeleteSubEvent(subEventId, now, actor)
        enqueueAndAudit(
            entityType = "SUB_EVENT",
            entityId = subEventId,
            op = "DELETE",
            summary = "Removed function ${existing.title}",
            actor = actor
        )
    }

    suspend fun saveCue(cue: TimelineCueEntity, actor: String): TimelineCueEntity {
        val now = System.currentTimeMillis()
        val id = cue.id.ifBlank { "cue_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (cue.id.isNotBlank()) scheduleDao.getCueById(cue.id) else null
        val normalized = cue.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            title = cue.title.trim(),
            locationNote = cue.locationNote?.trim()?.ifBlank { null },
            startTimeMinutes = cue.startTimeMinutes.coerceIn(0, 1439),
            durationMinutes = cue.durationMinutes.coerceAtLeast(5)
        )
        scheduleDao.upsertCue(normalized)
        enqueueAndAudit(
            entityType = "TIMELINE_CUE",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "${normalized.title} @ ${TimelineTimeUtils.formatMinutes12h(normalized.startTimeMinutes)}",
            actor = actor
        )
        return normalized
    }

    suspend fun updateCueStatus(cueId: String, status: String, actor: String) {
        val now = System.currentTimeMillis()
        scheduleDao.updateCueStatus(cueId, status, now, actor)
        enqueueAndAudit(
            entityType = "TIMELINE_CUE",
            entityId = cueId,
            op = "STATUS",
            summary = "Cue status set to $status",
            actor = actor
        )
    }

    suspend fun deleteCue(cueId: String, actor: String) {
        val existing = scheduleDao.getCueById(cueId) ?: return
        val now = System.currentTimeMillis()
        scheduleDao.softDeleteCue(cueId, now, actor)
        enqueueAndAudit(
            entityType = "TIMELINE_CUE",
            entityId = cueId,
            op = "DELETE",
            summary = "Removed cue ${existing.title}",
            actor = actor
        )
    }

    /**
     * Shifts the target cue by deltaMinutes. When autoShiftEnabled is true on the target cue,
     * also shifts all subsequent cues belonging to the same subEventId sequence by deltaMinutes.
     * Returns the count of *following* cues shifted.
     */
    suspend fun shiftCueAndFollowing(
        eventId: String,
        cueId: String,
        deltaMinutes: Int,
        actor: String
    ): Int {
        if (deltaMinutes == 0) return 0
        val all = scheduleDao.getCuesForEvent(eventId)
        val target = all.firstOrNull { it.id == cueId } ?: return 0
        val now = System.currentTimeMillis()

        val updated = mutableListOf<TimelineCueEntity>()
        updated.add(
            target.copy(
                startTimeMinutes = (target.startTimeMinutes + deltaMinutes).coerceIn(0, 1439),
                status = if (deltaMinutes > 0 && target.status == CueStatus.PENDING) CueStatus.DELAYED else target.status,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )

        var followingCount = 0
        if (target.autoShiftEnabled) {
            val sequence = all
                .filter { it.subEventId == target.subEventId }
                .sortedWith(compareBy({ it.startTimeMinutes }, { it.sortOrder }, { it.id }))
            val targetIdx = sequence.indexOfFirst { it.id == target.id }
            if (targetIdx >= 0) {
                for (i in (targetIdx + 1) until sequence.size) {
                    val cue = sequence[i]
                    updated.add(
                        cue.copy(
                            startTimeMinutes = (cue.startTimeMinutes + deltaMinutes).coerceIn(0, 1439),
                            updatedAt = now,
                            updatedBy = actor,
                            syncStatus = SyncStatus.PENDING.name
                        )
                    )
                    followingCount++
                }
            }
        }

        scheduleDao.upsertCues(updated)
        enqueueAndAudit(
            entityType = "TIMELINE_CUE",
            entityId = cueId,
            op = "SHIFT",
            summary = "Shifted ${target.title} and $followingCount following cues by ${TimelineTimeUtils.formatDelta(deltaMinutes)}",
            actor = actor
        )
        return followingCount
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

    private fun starterSubEvents(now: Long): List<SubEventEntity> = listOf(
        SubEventEntity(
            id = "sub_seed_haldi",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            parentEventId = SeedData.EVENT_WEDDING_ID,
            title = "Haldi",
            eventDate = "2026-12-12",
            startTime = "10:00",
            endTime = "13:00",
            venueHall = "Poolside Courtyard",
            guestCount = 120,
            packageAmount = 85000.0,
            notes = "Marigold floral canopy, yellow seating drapes, welcome lassi counter",
            sortOrder = 1
        ),
        SubEventEntity(
            id = "sub_seed_sangeet",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            parentEventId = SeedData.EVENT_WEDDING_ID,
            title = "Sangeet",
            eventDate = "2026-12-12",
            startTime = "19:00",
            endTime = "23:30",
            venueHall = "Crystal Ballroom",
            guestCount = 260,
            packageAmount = 165000.0,
            notes = "LED wall stage, DJ truss lighting, live chaat & mocktail bar",
            sortOrder = 2
        ),
        SubEventEntity(
            id = "sub_seed_reception",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            parentEventId = SeedData.EVENT_WEDDING_ID,
            title = "Wedding Reception",
            eventDate = "2026-12-13",
            startTime = "18:30",
            endTime = "23:45",
            venueHall = "Grand Banquet Lawn",
            guestCount = 450,
            packageAmount = 240000.0,
            notes = "Main buffet setup, VIP sit-down tables (40 guests), photo booth at entry",
            sortOrder = 3
        )
    )

    private fun starterCues(now: Long): List<TimelineCueEntity> = listOf(
        TimelineCueEntity(
            id = "cue_seed_1",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            subEventId = "sub_seed_haldi",
            title = "Floral Canopy & Seating Check",
            startTimeMinutes = 540, // 09:00 AM
            durationMinutes = 45,
            assignedVendorOrRole = "Decorator",
            locationNote = "Poolside Courtyard",
            status = CueStatus.DONE,
            sortOrder = 1
        ),
        TimelineCueEntity(
            id = "cue_seed_2",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            subEventId = "sub_seed_haldi",
            title = "Welcome Drink & Breakfast Service",
            startTimeMinutes = 600, // 10:00 AM
            durationMinutes = 60,
            assignedVendorOrRole = "Catering",
            locationNote = "Courtyard East Bar",
            status = CueStatus.PENDING,
            sortOrder = 2
        ),
        TimelineCueEntity(
            id = "cue_seed_3",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            subEventId = "sub_seed_sangeet",
            title = "Sound Check & LED Wall Calibration",
            startTimeMinutes = 1050, // 05:30 PM
            durationMinutes = 60,
            assignedVendorOrRole = "DJ / Sound",
            locationNote = "Crystal Ballroom Stage",
            status = CueStatus.PENDING,
            sortOrder = 3
        ),
        TimelineCueEntity(
            id = "cue_seed_4",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            subEventId = "sub_seed_sangeet",
            title = "Family Performances & Couple Entry",
            startTimeMinutes = 1170, // 07:30 PM
            durationMinutes = 90,
            assignedVendorOrRole = "Photo/Video",
            locationNote = "Main Stage & Runway",
            status = CueStatus.PENDING,
            sortOrder = 4
        ),
        TimelineCueEntity(
            id = "cue_seed_5",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            subEventId = "sub_seed_reception",
            title = "Grand Buffet & VIP Sit-Down Dinner",
            startTimeMinutes = 1230, // 08:30 PM
            durationMinutes = 120,
            assignedVendorOrRole = "Catering",
            locationNote = "Grand Banquet Lawn",
            status = CueStatus.PENDING,
            sortOrder = 5
        )
    )
}
