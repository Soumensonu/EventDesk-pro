package com.example.feature.finance.domain

import com.example.core.database.finance.ClientQuotationEntity
import com.example.core.database.finance.LedgerEntryEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class QuotationStatus(val label: String) {
    DRAFT("Draft"),
    SENT("Sent"),
    CONFIRMED("Confirmed"),
    FINALIZED("Finalized")
}

enum class PartyType(val label: String) {
    CLIENT("Client"),
    VENDOR("Vendor"),
    STAFF("Staff"),
    PETTY_CASH("Petty Cash"),
    MISC("Misc")
}

enum class LedgerDirection(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense")
}

enum class LedgerCategory(val label: String, val defaultDirection: LedgerDirection, val defaultParty: PartyType) {
    CLIENT_PAYMENT("Client Payment", LedgerDirection.INCOME, PartyType.CLIENT),
    VENDOR_BILL("Vendor Bill", LedgerDirection.EXPENSE, PartyType.VENDOR),
    VENDOR_PAYMENT("Vendor Payment", LedgerDirection.EXPENSE, PartyType.VENDOR),
    GROCERY_BILL("Grocery Bill", LedgerDirection.EXPENSE, PartyType.VENDOR),
    STAFF_WAGE("Staff Wage", LedgerDirection.EXPENSE, PartyType.STAFF),
    PETTY_CASH_SPEND("Petty Cash Spend", LedgerDirection.EXPENSE, PartyType.PETTY_CASH),
    DAMAGE_RECOVERY("Damage Recovery", LedgerDirection.INCOME, PartyType.CLIENT),
    VENDOR_PENALTY("Vendor Penalty", LedgerDirection.INCOME, PartyType.VENDOR),
    MAINTENANCE_EXPENSE("Maintenance & Service", LedgerDirection.EXPENSE, PartyType.MISC),
    OTHER_EXPENSE("Other Expense", LedgerDirection.EXPENSE, PartyType.MISC)
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank"),
    CHEQUE("Cheque")
}

enum class ApprovalStatus(val label: String) {
    APPROVED("Approved"),
    PENDING_APPROVAL("Pending"),
    REJECTED("Rejected")
}

enum class FinanceDocType(val title: String) {
    QUOTATION("CLIENT QUOTATION"),
    FINAL_INVOICE("FINAL INVOICE / RECEIPT")
}

data class EventFinanceSnapshot(
    val eventId: String,
    val eventTitle: String,
    val quotation: ClientQuotationEntity?,
    // Client Bill Aggregation
    val basePackageAmount: Long,
    val extraPlatesCount: Int,
    val extraPlateRate: Long,
    val autoExtraPlatesAmount: Long,
    val autoClientDamageRecovery: Long,
    val lodgingClientAddOn: Long,
    val travelsClientAddOn: Long,
    val printingClientAddOn: Long,
    val discountAmount: Long,
    val taxableSubtotal: Long,
    val gstEnabled: Boolean,
    val gstPercent: Double,
    val gstAmount: Long,
    val grandClientReceivable: Long,
    val clientCollected: Long,
    val clientBalanceDue: Long,
    // Vendor Udhaari & Cost Aggregation
    val cateringVendorCost: Long,
    val stockVendorRentalCost: Long,
    val stockVendorPenaltyDeduction: Long,
    val lodgingVendorCost: Long,
    val travelsVendorCost: Long,
    val printingVendorCost: Long,
    val ledgerVendorBills: Long,
    val ledgerVendorPayments: Long,
    val totalVendorGross: Long,
    val totalVendorPayableDue: Long,
    // P&L
    val approvedGrocerySpend: Long,
    val approvedPettyCashSpend: Long,
    val approvedOtherExpense: Long,
    val staffTotalWages: Long,
    val staffSettledWages: Long,
    val staffPendingWages: Long,
    val totalOperatingCost: Long,
    val netProfitLoss: Long,
    val profitMarginPercent: Float,
    val pendingPettyCashCount: Int
)

data class VendorPayableRow(
    val id: String,
    val eventId: String,
    val eventTitle: String,
    val vendorName: String,
    val sourceTag: String, // CATERING | STOCK | LODGING | TRAVELS | PRINTING | LEDGER
    val grossBilled: Long,
    val penaltyDeducted: Long,
    val paidAmount: Long,
    val balanceDue: Long
)

data class SeasonFinanceSummary(
    val totalReceivable: Long,
    val totalCollected: Long,
    val totalClientDues: Long,
    val totalVendorPayables: Long,
    val totalOperatingCost: Long,
    val netProfitLoss: Long,
    val profitMarginPercent: Float,
    val collectionRatio: Float,
    val pendingPettyCashApprovals: Int,
    val eventSnapshots: List<EventFinanceSnapshot>,
    val vendorPayableRows: List<VendorPayableRow>
)

data class SupervisorWalletSummary(
    val supervisorRole: String,
    val supervisorName: String,
    val totalHandedOver: Long,
    val approvedSpent: Long,
    val pendingSpent: Long,
    val rejectedSpent: Long,
    val balanceRemaining: Long,
    val pendingCount: Int,
    val approvedCount: Int,
    val rejectedCount: Int,
    val entries: List<LedgerEntryEntity>
)

fun formatFinanceDateTime(epochMs: Long): String =
    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(epochMs))

fun formatFinanceDate(epochMs: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(epochMs))
