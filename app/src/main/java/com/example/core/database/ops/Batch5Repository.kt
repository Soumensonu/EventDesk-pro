package com.example.core.database.ops

import android.content.Context
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.SyncStatus
import com.example.feature.stock.qr.QrCodeUtils
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class Batch5Repository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val fuelDao = db.fuelTripDao()
    private val passDao = db.guestPassDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val allFuelLogs: Flow<List<FuelTripLogEntity>> = fuelDao.observeAllLogs()
    val allGuestPasses: Flow<List<GuestPassEntity>> = passDao.observeAllPasses()

    fun observePassesForEvent(eventId: String): Flow<List<GuestPassEntity>> =
        passDao.observePassesForEvent(eventId)

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (fuelDao.countAll() == 0) {
            fuelDao.upsertAll(starterFuelLogs(now))
        }
        if (passDao.countAll() == 0) {
            passDao.upsertAll(starterGuestPasses(now))
        }
    }

    suspend fun saveFuelLog(log: FuelTripLogEntity, actor: String): FuelTripLogEntity {
        val now = System.currentTimeMillis()
        val id = log.id.ifBlank { "fuel_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (log.id.isNotBlank()) fuelDao.getById(log.id) else null
        val normalized = log.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            assetName = log.assetName.trim(),
            operatorName = log.operatorName?.trim()?.ifBlank { null },
            notes = log.notes.trim(),
            fuelIssued = log.fuelIssued.coerceAtLeast(0.0),
            fuelReturned = log.fuelReturned.coerceAtLeast(0.0)
        )
        fuelDao.upsert(normalized)
        enqueueAndAudit(
            entityType = "FUEL_TRIP_LOG",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "${normalized.assetName} (${Batch5Formatters.formatDecimal(normalized.netFuelConsumed)} ${normalized.fuelUnit})",
            actor = actor
        )
        return normalized
    }

    suspend fun deleteFuelLog(logId: String, actor: String) {
        val existing = fuelDao.getById(logId) ?: return
        val now = System.currentTimeMillis()
        fuelDao.softDelete(logId, now, actor)
        enqueueAndAudit(
            entityType = "FUEL_TRIP_LOG",
            entityId = logId,
            op = "DELETE",
            summary = "Deleted fuel log for ${existing.assetName}",
            actor = actor
        )
    }

    suspend fun saveGuestPass(pass: GuestPassEntity, actor: String): GuestPassEntity {
        val now = System.currentTimeMillis()
        val id = pass.id.ifBlank { "pass_${UUID.randomUUID().toString().take(8)}" }
        val existing = if (pass.id.isNotBlank()) passDao.getById(pass.id) else null
        val token = existing?.qrCodeToken?.ifBlank { QrCodeUtils.passQrPayload(pass.eventId, id) }
            ?: QrCodeUtils.passQrPayload(pass.eventId, id)
        val normalized = pass.copy(
            id = id,
            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            guestName = pass.guestName.trim(),
            phone = pass.phone?.trim()?.ifBlank { null },
            tableOrZone = pass.tableOrZone?.trim()?.ifBlank { null },
            qrCodeToken = token
        )
        passDao.upsert(normalized)
        enqueueAndAudit(
            entityType = "GUEST_PASS",
            entityId = id,
            op = if (existing == null) "CREATE" else "UPDATE",
            summary = "${normalized.guestName} (${normalized.passTier})",
            actor = actor
        )
        return normalized
    }

    suspend fun batchAddPasses(
        eventId: String,
        rawNames: String,
        tier: String,
        tableOrZone: String?,
        actor: String
    ): Int {
        val names = rawNames
            .split(",", "\n", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (names.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val passes = names.map { name ->
            val id = "pass_${UUID.randomUUID().toString().take(8)}"
            GuestPassEntity(
                id = id,
                updatedAt = now,
                updatedBy = actor,
                eventId = eventId,
                guestName = name,
                passTier = tier,
                tableOrZone = tableOrZone?.trim()?.ifBlank { null },
                qrCodeToken = QrCodeUtils.passQrPayload(eventId, id)
            )
        }
        passDao.upsertAll(passes)
        enqueueAndAudit(
            entityType = "GUEST_PASS",
            entityId = eventId,
            op = "BATCH_CREATE",
            summary = "Added ${passes.size} $tier passes",
            actor = actor
        )
        return passes.size
    }

    suspend fun toggleCheckIn(passId: String, checkedIn: Boolean, actor: String) {
        val now = System.currentTimeMillis()
        passDao.setCheckedIn(
            id = passId,
            checkedIn = checkedIn,
            checkedInAt = if (checkedIn) now else null,
            updatedAt = now,
            updatedBy = actor
        )
        enqueueAndAudit(
            entityType = "GUEST_PASS",
            entityId = passId,
            op = if (checkedIn) "CHECK_IN" else "UNDO_CHECK_IN",
            summary = if (checkedIn) "Checked in guest pass $passId" else "Reset check-in $passId",
            actor = actor
        )
    }

    suspend fun checkInByToken(token: String, actor: String): GuestPassEntity? {
        val clean = token.trim()
        val pass = passDao.findByToken(clean) ?: return null
        if (!pass.isCheckedIn) {
            toggleCheckIn(pass.id, true, actor)
        }
        return pass.copy(isCheckedIn = true, checkedInAt = pass.checkedInAt ?: System.currentTimeMillis())
    }

    suspend fun deleteGuestPass(passId: String, actor: String) {
        val existing = passDao.getById(passId) ?: return
        val now = System.currentTimeMillis()
        passDao.softDelete(passId, now, actor)
        enqueueAndAudit(
            entityType = "GUEST_PASS",
            entityId = passId,
            op = "DELETE",
            summary = "Removed pass for ${existing.guestName}",
            actor = actor
        )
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

    private fun starterFuelLogs(now: Long): List<FuelTripLogEntity> = listOf(
        FuelTripLogEntity(
            id = "fuel_seed_gen1",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            assetName = "Generator 62kVA",
            logType = FuelLogType.GENERATOR,
            logDate = "2026-12-12",
            fuelUnit = "ltr",
            fuelIssued = 60.0,
            fuelReturned = 12.5,
            meterStart = 1240.0,
            meterEnd = 1248.5,
            fuelRatePerUnit = 92.5,
            operatorName = "Ramesh Yadav",
            notes = "Sangeet & Haldi backup power"
        ),
        FuelTripLogEntity(
            id = "fuel_seed_veh1",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            assetName = "Pickup Van (WB-02-AB-1142)",
            logType = FuelLogType.VEHICLE,
            logDate = "2026-12-11",
            fuelUnit = "ltr",
            fuelIssued = 30.0,
            fuelReturned = 4.0,
            meterStart = 45210.0,
            meterEnd = 45328.0,
            fuelRatePerUnit = 92.5,
            operatorName = "Sujit Driver",
            notes = "Stage truss & decor dispatch"
        )
    )

    private fun starterGuestPasses(now: Long): List<GuestPassEntity> = listOf(
        GuestPassEntity(
            id = "pass_seed_1",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            guestName = "Mr. Arvind Chatterjee",
            phone = "+91 98300 44101",
            passTier = PassTier.VIP,
            tableOrZone = "VIP Table 1",
            qrCodeToken = QrCodeUtils.passQrPayload(SeedData.EVENT_WEDDING_ID, "pass_seed_1"),
            isCheckedIn = true,
            checkedInAt = now - 3600_000L
        ),
        GuestPassEntity(
            id = "pass_seed_2",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            guestName = "Dr. Debashish Sen",
            passTier = PassTier.VIP,
            tableOrZone = "VIP Table 2",
            qrCodeToken = QrCodeUtils.passQrPayload(SeedData.EVENT_WEDDING_ID, "pass_seed_2"),
            isCheckedIn = false
        ),
        GuestPassEntity(
            id = "pass_seed_3",
            updatedAt = now,
            syncStatus = SyncStatus.SYNCED.name,
            eventId = SeedData.EVENT_WEDDING_ID,
            guestName = "Suman Ghosh (Kitchen Lead)",
            passTier = PassTier.STAFF,
            tableOrZone = "Backstage / Kitchen",
            qrCodeToken = QrCodeUtils.passQrPayload(SeedData.EVENT_WEDDING_ID, "pass_seed_3"),
            isCheckedIn = true,
            checkedInAt = now - 7200_000L
        )
    )
}
