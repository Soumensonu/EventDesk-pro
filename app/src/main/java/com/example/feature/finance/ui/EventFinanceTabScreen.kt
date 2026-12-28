package com.example.feature.finance.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.finance.StaffAttendanceEntity
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.InvoicePdfGenerator
import com.example.core.types.EventRecord
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.finance.domain.FinanceCalculator
import com.example.feature.finance.domain.FinanceDocType
import com.example.feature.finance.domain.LedgerCategory
import com.example.feature.finance.domain.formatFinanceDateTime
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.stock.ui.StockDataState
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

@Composable
fun EventFinanceTabScreen(
    event: EventRecord,
    businessName: String,
    businessId: String,
    activeActorCode: String,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    financeState: FinanceDataState,
    financeViewModel: FinanceViewModel,
    cateringState: CateringDataState,
    stockState: StockDataState,
    logisticsState: LogisticsDataState,
    onToast: (String) -> Unit,
    invoiceSignatures: List<com.example.core.database.proof.DocumentSignatureEntity> = emptyList(),
    subEvents: List<com.example.core.database.events.SubEventEntity> = emptyList()
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Bill & Quote, 1 = Ledger & P&L, 2 = Vendors & Staff

    var showQuoteDialog by remember { mutableStateOf(false) }
    var showSlabDialog by remember { mutableStateOf(false) }
    var showLedgerDialog by remember { mutableStateOf(false) }
    var ledgerDialogPreset by remember { mutableStateOf<Triple<LedgerCategory, String, Long>?>(null) }
    var showStaffDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffAttendanceEntity?>(null) }

    val snapshot = remember(event, financeState, cateringState, stockState, logisticsState) {
        financeState.snapshotForEvent(event, cateringState, stockState, logisticsState)
    }
    val quotation = financeState.quotationForEvent(event.id)
    val slabs = financeState.slabsForEvent(event.id)
    val ledger = financeState.ledgerForEvent(event.id)
    val staffRows = financeState.staffForEvent(event.id)
    val vendorRows = remember(event, snapshot, financeState.ledgerEntries) {
        FinanceCalculator.buildVendorPayableRows(event, snapshot, financeState.ledgerEntries)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("event_finance_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FinanceChip("Bill & Quote", subTab == 0) { subTab = 0 }
                FinanceChip("Ledger & P&L", subTab == 1) { subTab = 1 }
                FinanceChip("Vendors & Staff", subTab == 2) { subTab = 2 }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quotation?.quotationNumber ?: "AUTO ESTIMATE", style = EventDeskTypography.labelSmall, color = tokens.goldAccent)
                                Text("Grand Client Receivable", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                            }
                            IconButton(onClick = { showQuoteDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit quotation", tint = tokens.goldAccent)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        CurrencyText(snapshot.grandClientReceivable, privacyMasked, EventDeskTypography.displayMedium, tokens.goldText)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Collected", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snapshot.clientCollected, privacyMasked, EventDeskTypography.titleMedium, StatusEmerald)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Balance Due", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snapshot.clientBalanceDue, privacyMasked, EventDeskTypography.titleMedium, if (snapshot.clientBalanceDue > 0L) StatusCrimson else StatusEmerald)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        BillLine("Base Package", snapshot.basePackageAmount, privacyMasked)
                        if (snapshot.autoExtraPlatesAmount > 0L) BillLine("Extra Plates (${snapshot.extraPlatesCount} × ₹${snapshot.extraPlateRate})", snapshot.autoExtraPlatesAmount, privacyMasked)
                        if (snapshot.autoClientDamageRecovery > 0L) BillLine("Damage Recovery", snapshot.autoClientDamageRecovery, privacyMasked)
                        if (snapshot.lodgingClientAddOn > 0L) BillLine("Lodging Add-on", snapshot.lodgingClientAddOn, privacyMasked)
                        if (snapshot.travelsClientAddOn > 0L) BillLine("Travels Add-on", snapshot.travelsClientAddOn, privacyMasked)
                        if (snapshot.printingClientAddOn > 0L) BillLine("Printing & Branding", snapshot.printingClientAddOn, privacyMasked)
                        if (snapshot.discountAmount > 0L) BillLine("Discount", -snapshot.discountAmount, privacyMasked)
                        BillLine(if (snapshot.gstEnabled) "GST (${snapshot.gstPercent}%)" else "GST (Exempt)", snapshot.gstAmount, privacyMasked)
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldPrimaryButton(
                                text = "Quote PDF",
                                onClick = {
                                    val file = InvoicePdfGenerator.generatePdf(
                                        context, businessName, businessId, event.title, event.venue,
                                        FinanceDocType.QUOTATION, snapshot, quotation, slabs, shareLanguage,
                                        signatures = invoiceSignatures
                                    )
                                    InvoicePdfGenerator.sharePdf(context, file, "Client Quotation (${shareLanguage.englishName})")
                                    onToast("Generated ${shareLanguage.englishName} Quotation PDF")
                                },
                                modifier = Modifier.weight(1f),
                                leadingContent = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) }
                            )
                            GoldPrimaryButton(
                                text = "Invoice PDF",
                                onClick = {
                                    val file = InvoicePdfGenerator.generatePdf(
                                        context, businessName, businessId, event.title, event.venue,
                                        FinanceDocType.FINAL_INVOICE, snapshot, quotation, slabs, shareLanguage,
                                        signatures = invoiceSignatures
                                    )
                                    InvoicePdfGenerator.sharePdf(context, file, "Final Invoice (${shareLanguage.englishName})")
                                    onToast("Generated ${shareLanguage.englishName} Invoice PDF")
                                },
                                modifier = Modifier.weight(1f),
                                leadingContent = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) }
                            )
                        }
                        if (subEvents.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            val subTotal = subEvents.sumOf { (it.packageAmount ?: 0.0).toLong() }
                            BillLine("Sub-Events / Functions (${subEvents.size})", subTotal, privacyMasked)
                            Spacer(Modifier.height(6.dp))
                            GoldPrimaryButton(
                                text = "Consolidated Invoice PDF",
                                onClick = {
                                    val file = InvoicePdfGenerator.generateConsolidatedInvoicePdf(
                                        context = context,
                                        businessName = businessName,
                                        businessId = businessId,
                                        eventTitle = event.title,
                                        venue = event.venue,
                                        dateRange = "${event.startDate} – ${event.endDate}",
                                        snapshot = snapshot,
                                        quotation = quotation,
                                        subEvents = subEvents,
                                        language = shareLanguage,
                                        signatures = invoiceSignatures
                                    )
                                    InvoicePdfGenerator.sharePdf(context, file, "Consolidated Invoice (${shareLanguage.englishName})")
                                    onToast("Generated Consolidated Invoice PDF (${subEvents.size} functions)")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("finance_consolidated_invoice_button"),
                                leadingContent = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) }
                            )
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Payment Slabs (${slabs.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                        TextButton(onClick = { showSlabDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Slab", color = tokens.goldText)
                        }
                    }
                }
                items(slabs, key = { it.id }) { slab ->
                    GlassCard(cornerRadius = 16.dp, goldBorder = !slab.isPaid, contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { financeViewModel.toggleSlabPaid(slab, activeActorCode, onToast) }) {
                                Icon(
                                    if (slab.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle paid",
                                    tint = if (slab.isPaid) StatusEmerald else StatusAmber
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slab.slabTitle, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("${slab.percent}% • Due ${slab.dueDate}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                CurrencyText(slab.expectedAmount, privacyMasked, EventDeskTypography.labelLarge, if (slab.isPaid) StatusEmerald else tokens.goldText)
                                StatusPill(if (slab.isPaid) "PAID" else "DUE", if (slab.isPaid) StatusEmerald else StatusAmber, dotVisible = false)
                            }
                            IconButton(onClick = { financeViewModel.deletePaymentSlab(slab.id, activeActorCode, onToast) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete slab", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    val isProfit = snapshot.netProfitLoss >= 0L
                    GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Event Net Profit / Loss", style = EventDeskTypography.titleMedium, color = tokens.textMuted)
                            StatusPill("${"%.1f".format(snapshot.profitMarginPercent)}% Margin", if (isProfit) StatusEmerald else StatusCrimson, dotVisible = false)
                        }
                        Spacer(Modifier.height(6.dp))
                        CurrencyText(snapshot.netProfitLoss, privacyMasked, EventDeskTypography.displayMedium, if (isProfit) StatusEmerald else StatusCrimson)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Client Bill", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snapshot.grandClientReceivable, privacyMasked, EventDeskTypography.labelLarge, tokens.goldText, compact = true)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total Cost", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snapshot.totalOperatingCost, privacyMasked, EventDeskTypography.labelLarge, StatusAmber, compact = true)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Staff Wages", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snapshot.staffTotalWages, privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary, compact = true)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldPrimaryButton(
                                text = "+ Record Entry",
                                onClick = {
                                    ledgerDialogPreset = null
                                    showLedgerDialog = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { financeViewModel.syncSnapshotToEvent(snapshot, activeActorCode, onToast) }) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sync Home", color = tokens.goldText)
                            }
                        }
                    }
                }
                item {
                    Text("Payment & Expense Ledger (${ledger.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                }
                items(ledger, key = { it.id }) { entry ->
                    val isIncome = entry.direction == "INCOME"
                    val statusColor = when (entry.approvalStatus) {
                        "APPROVED" -> StatusEmerald
                        "REJECTED" -> StatusCrimson
                        else -> StatusAmber
                    }
                    GlassCard(cornerRadius = 14.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.partyName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("${entry.category.replace("_", " ")} • ${entry.paymentMode} • ${formatFinanceDateTime(entry.timestamp)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                if (entry.referenceNote.isNotBlank()) {
                                    Text(entry.referenceNote, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                CurrencyText(entry.amount, privacyMasked, EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), if (isIncome) StatusEmerald else tokens.textPrimary)
                                StatusPill(entry.approvalStatus.replace("_APPROVAL", ""), statusColor, dotVisible = false)
                            }
                        }
                        if (entry.approvalStatus == "PENDING_APPROVAL") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { financeViewModel.rejectLedgerEntry(entry.id, activeActorCode, onToast) }) {
                                    Text("Reject", color = StatusCrimson)
                                }
                                TextButton(onClick = { financeViewModel.approveLedgerEntry(entry.id, activeActorCode, onToast) }) {
                                    Text("Approve ✓", color = StatusEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Text("Vendor Udhaari (${vendorRows.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                }
                if (vendorRows.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 14.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
                            Text("No vendor payables linked yet.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                        }
                    }
                } else {
                    items(vendorRows, key = { it.id }) { row ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = row.balanceDue > 0L, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.vendorName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("${row.sourceTag} • Paid ₹${row.paidAmount}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    if (row.penaltyDeducted > 0L) {
                                        Text("Penalty deducted: ₹${row.penaltyDeducted}", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    CurrencyText(row.balanceDue, privacyMasked, EventDeskTypography.titleMedium, if (row.balanceDue > 0L) StatusCrimson else StatusEmerald)
                                    if (row.balanceDue > 0L) {
                                        TextButton(onClick = {
                                            ledgerDialogPreset = Triple(LedgerCategory.VENDOR_PAYMENT, row.vendorName, row.balanceDue)
                                            showLedgerDialog = true
                                        }) {
                                            Text("Pay Vendor", color = tokens.goldText, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Staff Attendance & Wages (${staffRows.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                        TextButton(onClick = { editingStaff = null; showStaffDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            Text("Add Staff", color = tokens.goldText)
                        }
                    }
                }
                items(staffRows, key = { it.id }) { s ->
                    val netDue = (s.dailyWage + s.overtimeAmount - s.advancePaid).coerceAtLeast(0L)
                    GlassCard(cornerRadius = 14.dp, goldBorder = !s.isSettled && netDue > 0L, contentPadding = PaddingValues(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.staffName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("${s.staffRole} • ${s.shiftDate} • ${if (s.isPresent) "Present" else "Absent"}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                Text("Wage ₹${s.dailyWage} + OT ₹${s.overtimeAmount} − Adv ₹${s.advancePaid}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                CurrencyText(netDue, privacyMasked, EventDeskTypography.labelLarge, if (s.isSettled) StatusEmerald else StatusAmber)
                                Row {
                                    if (!s.isSettled && s.isPresent) {
                                        TextButton(onClick = { financeViewModel.settleStaffWage(s, activeActorCode, onToast) }) {
                                            Text("Settle", color = StatusEmerald, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        StatusPill(if (s.isSettled) "SETTLED" else "ABSENT", if (s.isSettled) StatusEmerald else tokens.textMuted, dotVisible = false)
                                    }
                                    IconButton(onClick = { editingStaff = s; showStaffDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit staff", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuoteDialog) {
        QuotationEditorDialog(
            event = event,
            existing = quotation,
            onDismiss = { showQuoteDialog = false },
            onSave = { q ->
                financeViewModel.saveQuotation(q, activeActorCode, onToast)
                showQuoteDialog = false
            }
        )
    }
    if (showSlabDialog) {
        PaymentSlabDialog(
            eventId = event.id,
            quotationId = quotation?.id ?: "qt_${event.id}",
            onDismiss = { showSlabDialog = false },
            onSave = { slab ->
                financeViewModel.savePaymentSlab(slab, activeActorCode, onToast)
                showSlabDialog = false
            }
        )
    }
    if (showLedgerDialog) {
        val preset = ledgerDialogPreset
        LedgerEntryDialog(
            defaultCategory = preset?.first ?: LedgerCategory.CLIENT_PAYMENT,
            defaultPartyName = preset?.second ?: "",
            defaultAmount = preset?.third ?: 0L,
            onDismiss = { showLedgerDialog = false },
            onSubmit = { cat, party, amt, mode, note, photo ->
                financeViewModel.appendLedgerEntry(
                    eventId = event.id,
                    partyType = cat.defaultParty.name,
                    partyId = party.lowercase().replace(" ", "_"),
                    partyName = party,
                    direction = cat.defaultDirection.name,
                    category = cat.name,
                    amount = amt,
                    paymentMode = mode.name,
                    referenceNote = note,
                    billPhotoUri = photo,
                    isOwner = true,
                    loggedByRole = "OWNER",
                    loggedByName = "Owner",
                    actor = activeActorCode,
                    onDone = onToast
                )
                showLedgerDialog = false
            }
        )
    }
    if (showStaffDialog) {
        StaffAttendanceDialog(
            eventId = event.id,
            existing = editingStaff,
            onDismiss = { showStaffDialog = false },
            onSave = { row ->
                financeViewModel.saveStaffAttendance(row, activeActorCode, onToast)
                showStaffDialog = false
            }
        )
    }
}

@Composable
private fun BillLine(label: String, amount: Long, privacyMasked: Boolean) {
    val tokens = EventDeskTokens.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
        CurrencyText(amount, privacyMasked, EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold), if (amount < 0L) StatusEmerald else tokens.textPrimary)
    }
}
