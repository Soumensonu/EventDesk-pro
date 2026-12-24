package com.example.core.database.finance

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "client_quotations")
data class ClientQuotationEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val quotationNumber: String,
    val invoiceNumber: String,
    val clientName: String,
    val clientPhone: String,
    val clientAddress: String,
    val basePackageAmount: Long,
    val extraPlateRate: Long,
    val discountAmount: Long,
    val gstEnabled: Boolean,
    val gstPercent: Double = 18.0,
    val termsAndNotes: String,
    val status: String // DRAFT | SENT | CONFIRMED | FINALIZED
)

@Entity(tableName = "payment_slabs")
data class PaymentSlabEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val quotationId: String,
    val slabTitle: String,
    val percent: Double,
    val expectedAmount: Long,
    val dueDate: String,
    val isPaid: Boolean
)

/**
 * Strict append-only financial ledger.
 * Entries are never hard-deleted or overwritten in amount; only approval status transitions
 * (PENDING_APPROVAL -> APPROVED / REJECTED) are recorded with audit trail entries.
 */
@Entity(tableName = "ledger_entries")
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val partyType: String, // CLIENT | VENDOR | STAFF | PETTY_CASH | MISC
    val partyId: String,
    val partyName: String,
    val direction: String, // INCOME | EXPENSE
    val category: String, // CLIENT_PAYMENT | VENDOR_BILL | VENDOR_PAYMENT | GROCERY_BILL | STAFF_WAGE | PETTY_CASH_SPEND | DAMAGE_RECOVERY | VENDOR_PENALTY | OTHER_EXPENSE
    val amount: Long,
    val paymentMode: String, // CASH | UPI | BANK_TRANSFER | CHEQUE
    val referenceNote: String,
    val billPhotoUri: String?,
    val approvalStatus: String, // APPROVED | PENDING_APPROVAL | REJECTED
    val loggedByRole: String,
    val loggedByName: String,
    val timestamp: Long
)

@Entity(tableName = "petty_cash_wallets")
data class PettyCashWalletEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val supervisorId: String,
    val supervisorName: String,
    val amountHandedOver: Long,
    val timestamp: Long,
    val notes: String
)

@Entity(tableName = "staff_attendance")
data class StaffAttendanceEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val ownerBusinessId: String,
    val updatedAt: Long,
    val updatedBy: String,
    val syncStatus: String,
    val isDeleted: Boolean,
    val eventId: String,
    val staffName: String,
    val phone: String,
    val staffRole: String,
    val shiftDate: String,
    val dailyWage: Long,
    val overtimeAmount: Long,
    val advancePaid: Long,
    val isPresent: Boolean,
    val isSettled: Boolean
)
