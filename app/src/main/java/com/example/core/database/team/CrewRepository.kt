package com.example.core.database.team

import android.content.Context
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CrewRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val crewDao = db.crewDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val activeCrew: Flow<List<CrewMemberEntity>> = crewDao.observeActiveCrew()
    val allCrew: Flow<List<CrewMemberEntity>> = crewDao.observeAllCrew()
    val allAssignments: Flow<List<CrewAssignmentEntity>> = crewDao.observeAllAssignments()

    fun assignmentsByEvent(eventId: String): Flow<List<CrewAssignmentEntity>> =
        crewDao.observeAssignmentsByEvent(eventId)

    fun assignmentsByDate(shiftDate: String): Flow<List<CrewAssignmentEntity>> =
        crewDao.observeAssignmentsByDate(shiftDate)

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (crewDao.countCrewAll() == 0) {
            crewDao.upsertCrewAll(CrewSeedData.starterCrew(now))
            if (crewDao.countAssignmentsAll() == 0) {
                crewDao.upsertAssignmentsAll(CrewSeedData.starterAssignments(now))
            }
        }
    }

    suspend fun saveCrewMember(member: CrewMemberEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = member.id.ifBlank { "crew_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (member.id.isNotBlank()) crewDao.getCrewById(member.id) else null
        val normalized = member.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            name = member.name.trim(),
            phone = member.phone.trim(),
            notes = member.notes.trim()
        )
        crewDao.upsertCrew(normalized)
        enqueueAndAudit(
            entityType = "CREW_MEMBER",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "${normalized.name} (${normalized.role})",
            actor = actor
        )
    }

    suspend fun deleteCrewMember(crewId: String, actor: String) {
        val existing = crewDao.getCrewById(crewId) ?: return
        val now = System.currentTimeMillis()
        crewDao.softDeleteCrew(crewId, now, actor)
        crewDao.softDeleteAssignmentsForCrew(crewId, now, actor)
        enqueueAndAudit(
            entityType = "CREW_MEMBER",
            entityId = crewId,
            op = "DELETE",
            summary = "Removed crew member ${existing.name}",
            actor = actor
        )
    }

    suspend fun saveAssignment(assignment: CrewAssignmentEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = assignment.id.ifBlank { "asg_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (assignment.id.isNotBlank()) crewDao.getAssignmentById(assignment.id) else null
        val normalized = assignment.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            reportingLocation = assignment.reportingLocation.trim(),
            notes = assignment.notes.trim(),
            advancePaid = assignment.advancePaid.coerceAtLeast(0.0)
        )
        crewDao.upsertAssignment(normalized)
        enqueueAndAudit(
            entityType = "CREW_ASSIGNMENT",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "Assigned ${normalized.dutyRole} on ${normalized.shiftDate} (${normalized.startTime}-${normalized.endTime})",
            actor = actor
        )
    }

    suspend fun updateAssignmentStatus(assignmentId: String, status: String, actor: String) {
        val now = System.currentTimeMillis()
        crewDao.updateAssignmentStatus(assignmentId, status, now, actor)
        enqueueAndAudit(
            entityType = "CREW_ASSIGNMENT",
            entityId = assignmentId,
            op = "STATUS",
            summary = "Marked shift status $status",
            actor = actor
        )
    }

    suspend fun deleteAssignment(assignmentId: String, actor: String) {
        val existing = crewDao.getAssignmentById(assignmentId) ?: return
        val now = System.currentTimeMillis()
        crewDao.softDeleteAssignment(assignmentId, now, actor)
        enqueueAndAudit(
            entityType = "CREW_ASSIGNMENT",
            entityId = assignmentId,
            op = "DELETE",
            summary = "Removed shift on ${existing.shiftDate} (${existing.dutyRole})",
            actor = actor
        )
    }

    /**
     * Checks overlapping shifts for the same crew member on the same date across different events.
     */
    suspend fun findOverlappingAssignments(
        crewMemberId: String,
        shiftDate: String,
        startTime: String,
        endTime: String,
        eventId: String,
        excludeAssignmentId: String? = null
    ): List<CrewAssignmentEntity> {
        val existing = crewDao.getAssignmentsForCrewOnDate(crewMemberId, shiftDate)
        return existing.filter { other ->
            other.id != excludeAssignmentId &&
                other.eventId != eventId &&
                other.status != "Absent" &&
                shiftsOverlap(startTime, endTime, other.startTime, other.endTime)
        }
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

    companion object {
        fun parseTimeToMinutes(hhmm: String): Int {
            val parts = hhmm.trim().split(":")
            val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return 0
            val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            return h * 60 + m
        }

        fun shiftsOverlap(
            startA: String,
            endA: String,
            startB: String,
            endB: String
        ): Boolean {
            val sA = parseTimeToMinutes(startA)
            var eA = parseTimeToMinutes(endA)
            if (eA <= sA) eA += 24 * 60

            val sB = parseTimeToMinutes(startB)
            var eB = parseTimeToMinutes(endB)
            if (eB <= sB) eB += 24 * 60

            return sA < eB && sB < eA
        }
    }
}
