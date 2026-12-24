package com.example.core.database.finance

import android.content.Context
import com.example.core.db.AppDatabase
import com.example.core.db.AuditLogEntity
import com.example.core.db.SeedData
import com.example.core.db.SyncOutboxEntity
import com.example.core.types.SyncStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class FinanceRepository(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val quotationDao = db.clientQuotationDao()
    private val slabDao = db.paymentSlabDao()
    private val ledgerDao = db.ledgerEntryDao()
    private val walletDao = db.pettyCashWalletDao()
    private val staffDao = db.staffAttendanceDao()
    private val financeSyncDao = db.financeSyncRecordDao()
    private val eventDao = db.eventDao()
    private val outboxDao = db.syncOutboxDao()
    private val auditDao = db.auditLogDao()

    val quotations: Flow<List<ClientQuotationEntity>> = quotationDao.observeAll()
    val paymentSlabs: Flow<List<PaymentSlabEntity>> = slabDao.observeAll()
    val ledgerEntries: Flow<List<LedgerEntryEntity>> = ledgerDao.observeAll()
    val pettyCashWallets: Flow<List<PettyCashWalletEntity>> = walletDao.observeAll()
    val staffAttendance: Flow<List<StaffAttendanceEntity>> = staffDao.observeAll()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (quotationDao.countAll() == 0) quotationDao.upsertAll(FinanceSeedData.starterQuotations(now))
        if (slabDao.countAll() == 0) slabDao.upsertAll(FinanceSeedData.starterPaymentSlabs(now))
        if (ledgerDao.countAll() == 0) ledgerDao.insertAll(FinanceSeedData.starterLedgerEntries(now))
        if (walletDao.countAll() == 0) walletDao.upsertAll(FinanceSeedData.starterWallets(now))
        if (staffDao.countAll() == 0) staffDao.upsertAll(FinanceSeedData.starterStaffAttendance(now))
    }

    suspend fun saveQuotation(q: ClientQuotationEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = q.id.ifBlank { "qt_${UUID.randomUUID().toString().take(8)}" }
        val normalized = q.copy(
            id = id,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false
        )
        quotationDao.upsert(normalized)
        enqueueAndAudit("QUOTATION", id, "UPSERT", "${normalized.quotationNumber} (${normalized.status}) Base ₹${normalized.basePackageAmount}", actor)
    }

    suspend fun savePaymentSlab(slab: PaymentSlabEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = slab.id.ifBlank { "slb_${UUID.randomUUID().toString().take(8)}" }
        val normalized = slab.copy(
            id = id,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false
        )
        slabDao.upsert(normalized)
        enqueueAndAudit("PAYMENT_SLAB", id, "UPSERT", "${normalized.slabTitle} ₹${normalized.expectedAmount} (${if (normalized.isPaid) "PAID" else "DUE"})", actor)
    }

    suspend fun toggleSlabPaid(slab: PaymentSlabEntity, actor: String, alsoRecordLedger: Boolean = true) {
        val nextPaid = !slab.isPaid
        savePaymentSlab(slab.copy(isPaid = nextPaid), actor)
        if (nextPaid && alsoRecordLedger && slab.expectedAmount > 0L) {
            appendLedgerEntry(
                eventId = slab.eventId,
                partyType = "CLIENT",
                partyId = slab.quotationId,
                partyName = "Client Payment (${slab.slabTitle})",
                direction = "INCOME",
                category = "CLIENT_PAYMENT",
                amount = slab.expectedAmount,
                paymentMode = "UPI",
                referenceNote = "Slab cleared: ${slab.slabTitle}",
                billPhotoUri = null,
                isOwner = true,
                loggedByRole = "OWNER",
                loggedByName = "Owner",
                actor = actor
            )
        }
    }

    suspend fun deletePaymentSlab(id: String, actor: String) {
        slabDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("PAYMENT_SLAB", id, "DELETE", "Soft-deleted payment slab", actor)
    }

    /**
     * Strict append-only insert into ledger_entries.
     * Supervisor expenses are ALWAYS locked as PENDING_APPROVAL until approved by Owner.
     */
    suspend fun appendLedgerEntry(
        eventId: String,
        partyType: String,
        partyId: String,
        partyName: String,
        direction: String,
        category: String,
        amount: Long,
        paymentMode: String,
        referenceNote: String,
        billPhotoUri: String?,
        isOwner: Boolean,
        loggedByRole: String,
        loggedByName: String,
        actor: String
    ): LedgerEntryEntity {
        val now = System.currentTimeMillis()
        val id = "ldg_${UUID.randomUUID().toString().take(8)}"
        val approvalStatus = if (isOwner || partyType == "CLIENT") "APPROVED" else "PENDING_APPROVAL"
        val entry = LedgerEntryEntity(
            id = id,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false,
            eventId = eventId,
            partyType = partyType,
            partyId = partyId.ifBlank { partyType.lowercase() },
            partyName = partyName.trim().ifBlank { partyType },
            direction = direction,
            category = category,
            amount = amount.coerceAtLeast(1L),
            paymentMode = paymentMode,
            referenceNote = referenceNote.trim(),
            billPhotoUri = billPhotoUri,
            approvalStatus = approvalStatus,
            loggedByRole = loggedByRole,
            loggedByName = loggedByName,
            timestamp = now
        )
        ledgerDao.insert(entry)
        enqueueAndAudit("LEDGER", id, "APPEND", "$direction $category ₹${entry.amount} ($approvalStatus) — ${entry.partyName}", actor)
        return entry
    }

    suspend fun approveLedgerEntry(entryId: String, actor: String) {
        val entry = ledgerDao.getById(entryId) ?: return
        ledgerDao.updateApprovalStatus(entryId, "APPROVED", System.currentTimeMillis(), actor)
        enqueueAndAudit("LEDGER", entryId, "APPROVE", "Approved ₹${entry.amount} — ${entry.referenceNote.ifBlank { entry.partyName }}", actor)
    }

    suspend fun rejectLedgerEntry(entryId: String, actor: String) {
        val entry = ledgerDao.getById(entryId) ?: return
        ledgerDao.updateApprovalStatus(entryId, "REJECTED", System.currentTimeMillis(), actor)
        enqueueAndAudit("LEDGER", entryId, "REJECT", "Rejected ₹${entry.amount} — ${entry.referenceNote.ifBlank { entry.partyName }}", actor)
    }

    suspend fun handOverPettyCash(
        eventId: String,
        supervisorId: String,
        supervisorName: String,
        amount: Long,
        notes: String,
        actor: String
    ) {
        val now = System.currentTimeMillis()
        val id = "wal_${UUID.randomUUID().toString().take(8)}"
        walletDao.upsert(
            PettyCashWalletEntity(
                id = id,
                workspaceId = SeedData.OWNER_WORKSPACE_ID,
                ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name,
                isDeleted = false,
                eventId = eventId,
                supervisorId = supervisorId,
                supervisorName = supervisorName.trim().ifBlank { supervisorId },
                amountHandedOver = amount.coerceAtLeast(1L),
                timestamp = now,
                notes = notes.trim()
            )
        )
        enqueueAndAudit("PETTY_CASH_WALLET", id, "HANDOVER", "Handed over ₹$amount to $supervisorName", actor)
    }

    suspend fun saveStaffAttendance(row: StaffAttendanceEntity, actor: String) {
        val now = System.currentTimeMillis()
        val id = row.id.ifBlank { "stf_${UUID.randomUUID().toString().take(8)}" }
        val normalized = row.copy(
            id = id,
            workspaceId = SeedData.OWNER_WORKSPACE_ID,
            ownerBusinessId = SeedData.OWNER_BUSINESS_ID,
            updatedAt = now,
            updatedBy = actor,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false
        )
        staffDao.upsert(normalized)
        enqueueAndAudit("STAFF_ATTENDANCE", id, "UPSERT", "${normalized.staffName} (${if (normalized.isPresent) "P" else "A"})", actor)
    }

    suspend fun settleStaffWage(row: StaffAttendanceEntity, actor: String) {
        val payable = (row.dailyWage + row.overtimeAmount - row.advancePaid).coerceAtLeast(0L)
        saveStaffAttendance(row.copy(isSettled = true), actor)
        if (payable > 0L) {
            appendLedgerEntry(
                eventId = row.eventId,
                partyType = "STAFF",
                partyId = row.id,
                partyName = row.staffName,
                direction = "EXPENSE",
                category = "STAFF_WAGE",
                amount = payable,
                paymentMode = "CASH",
                referenceNote = "Wage settlement (${row.shiftDate} • ${row.staffRole})",
                billPhotoUri = null,
                isOwner = true,
                loggedByRole = "OWNER",
                loggedByName = "Owner",
                actor = actor
            )
        }
    }

    suspend fun deleteStaffAttendance(id: String, actor: String) {
        staffDao.softDelete(id, System.currentTimeMillis())
        enqueueAndAudit("STAFF_ATTENDANCE", id, "DELETE", "Removed staff attendance row", actor)
    }

    /**
     * Connects Group 5's finance_sync_records into live Event totals without duplicating ledger rows.
     */
    suspend fun syncEventFinanceSnapshotToEvent(
        eventId: String,
        grandClientBill: Long,
        totalCollected: Long,
        totalVendorPayable: Long,
        actor: String
    ) {
        val existing = eventDao.getById(eventId) ?: return
        val now = System.currentTimeMillis()
        eventDao.upsert(
            existing.copy(
                totalBudget = grandClientBill.coerceAtLeast(0L),
                amountCollected = totalCollected.coerceAtLeast(0L),
                vendorPayable = totalVendorPayable.coerceAtLeast(0L),
                updatedAt = now,
                updatedBy = actor,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        enqueueAndAudit(
            "EVENT_FINANCE_SYNC",
            eventId,
            "SYNC",
            "Updated Event totals: Bill ₹$grandClientBill | Collected ₹$totalCollected | Vendor Due ₹$totalVendorPayable",
            actor
        )
    }

    suspend fun getFinanceBridgeRecord(eventId: String) = financeSyncDao.getForEvent(eventId)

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
