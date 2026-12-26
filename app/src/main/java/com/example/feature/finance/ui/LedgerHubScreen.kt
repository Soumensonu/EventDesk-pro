package com.example.feature.finance.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.types.AppRole
import com.example.feature.catering.ui.CateringDataState
import com.example.feature.finance.domain.LedgerCategory
import com.example.feature.finance.domain.formatFinanceDateTime
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.stock.ui.StockDataState
import com.example.features.workspace.EventDeskUiState
import com.example.ui.theme.CircularProgressGoldRing
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ui.theme.StatusPill

@Composable
fun LedgerHubScreen(
    state: EventDeskUiState,
    financeState: FinanceDataState,
    financeViewModel: FinanceViewModel,
    cateringState: CateringDataState,
    stockState: StockDataState,
    logisticsState: LogisticsDataState,
    onApproveLegacyPettyCash: (String) -> Unit,
    onRejectLegacyPettyCash: (String) -> Unit = {},
    onSyncLogisticsEvent: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenReportsCenter: (() -> Unit)? = null,
    onOpenClients: (() -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val privacyMasked = state.prefs.privacyMasked
    var tab by remember { mutableIntStateOf(0) } // 0 = Approvals, 1 = Client Udhaari, 2 = Vendor Udhaari, 3 = P&L
    var showHandoverDialog by remember { mutableStateOf(false) }
    var showRecordPaymentDialog by remember { mutableStateOf(false) }
    var viewingPhotoUri by remember { mutableStateOf<String?>(null) }
    var payVendorTarget by remember { mutableStateOf<Triple<String, String, Long>?>(null) } // eventId, vendorName, amount

    val season = remember(state.events, financeState, cateringState, stockState, logisticsState) {
        financeState.seasonSummary(state.events, cateringState, stockState, logisticsState)
    }
    val pendingLedgerBills = financeState.pendingPettyCashEntries
    val legacyPendingBills = state.pettyCash.filter { !it.isCredit && !it.approved }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ledger_hub_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ledger & P&L Hub", style = EventDeskTypography.displayMedium, color = tokens.textPrimary)
                    Text("Approvals, receivables, vendor udhaari & live profit", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FinanceChip("Approvals (${pendingLedgerBills.size + legacyPendingBills.size})", tab == 0) { tab = 0 }
                FinanceChip("Client Udhaari", tab == 1) { tab = 1 }
                FinanceChip("Vendor Udhaari", tab == 2) { tab = 2 }
                FinanceChip("P&L", tab == 3) { tab = 3 }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showRecordPaymentDialog = true },
                enabled = state.events.isNotEmpty(),
                border = BorderStroke(1.dp, tokens.goldAccent),
                modifier = Modifier.fillMaxWidth().testTag("ledger_record_payment_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("+ Record Payment", color = tokens.goldText, fontWeight = FontWeight.Bold)
            }
            if (onOpenReportsCenter != null || onOpenClients != null) {
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onOpenReportsCenter != null) {
                        OutlinedButton(
                            onClick = onOpenReportsCenter,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier.weight(1f).testTag("ledger_open_reports_button")
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reports Center", color = tokens.goldText, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    if (onOpenClients != null) {
                        OutlinedButton(
                            onClick = onOpenClients,
                            border = BorderStroke(1.dp, tokens.glassBorder),
                            modifier = Modifier.weight(1f).testTag("ledger_open_clients_button")
                        ) {
                            Icon(Icons.Rounded.People, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clients CRM", color = StatusEmerald, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }

        when (tab) {
            0 -> {
                item {
                    GoldPrimaryButton(
                        text = "+ Hand Over Petty Cash Float",
                        onClick = { showHandoverDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        leadingContent = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) }
                    )
                }
                // Supervisor wallet balances
                item {
                    val roles = listOf(
                        AppRole.KITCHEN_SUPERVISOR to "Suman Ghosh",
                        AppRole.DECOR_STOCK_SUPERVISOR to "Ananya Roy",
                        AppRole.LOGISTICS_SUPERVISOR to "Rajesh Verma"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        roles.forEach { (role, name) ->
                            val w = financeState.supervisorWallet(role.name, name)
                            GlassCard(cornerRadius = 14.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("$name (${role.title.substringBefore(" ")})", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                        Text("Float ₹${w.totalHandedOver} • Spent ₹${w.approvedSpent} • Pending ${w.pendingCount}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    }
                                    CurrencyText(w.balanceRemaining, privacyMasked, EventDeskTypography.titleMedium, tokens.goldText)
                                }
                            }
                        }
                    }
                }
                item {
                    Text("Approval Queue (${pendingLedgerBills.size + legacyPendingBills.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                }
                if (pendingLedgerBills.isEmpty() && legacyPendingBills.isEmpty()) {
                    item {
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald)
                                Spacer(Modifier.width(8.dp))
                                Text("All supervisor field bills are cleared!", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            }
                        }
                    }
                } else {
                    items(pendingLedgerBills, key = { it.id }) { entry ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = true, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.referenceNote.ifBlank { entry.partyName }, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("${entry.loggedByName} • ${formatFinanceDateTime(entry.timestamp)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                CurrencyText(entry.amount, privacyMasked, EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold), StatusAmber)
                            }
                            if (!entry.billPhotoUri.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    onClick = { viewingPhotoUri = entry.billPhotoUri },
                                    shape = RoundedCornerShape(12.dp),
                                    color = tokens.chipFill,
                                    border = BorderStroke(1.dp, tokens.subtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = entry.billPhotoUri,
                                            contentDescription = "Bill photo thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(16.dp))
                                        Text("View Bill Photo", style = EventDeskTypography.labelLarge, color = tokens.goldText)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { financeViewModel.rejectLedgerEntry(entry.id, state.activeWorkspaceCode, onToast) },
                                    border = BorderStroke(1.dp, StatusCrimson),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCrimson),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reject", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { financeViewModel.approveLedgerEntry(entry.id, state.activeWorkspaceCode, onToast) },
                                    border = BorderStroke(1.dp, StatusEmerald),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusEmerald),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Approve Bill ✓", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    items(legacyPendingBills, key = { "leg_${it.id}" }) { bill ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = true, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("${bill.supervisorRole.title} • ${bill.createdAtLabel}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                CurrencyText(bill.amount, privacyMasked, EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold), StatusAmber)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onRejectLegacyPettyCash(bill.id) },
                                    border = BorderStroke(1.dp, StatusCrimson),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusCrimson),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reject", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onApproveLegacyPettyCash(bill.id) },
                                    border = BorderStroke(1.dp, StatusEmerald),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusEmerald),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Approve Bill ✓", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Total Client Dues", style = EventDeskTypography.titleMedium, color = tokens.textMuted)
                        }
                        Spacer(Modifier.height(4.dp))
                        CurrencyText(season.totalClientDues, privacyMasked, EventDeskTypography.displayMedium, tokens.goldText)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Collected ${(season.collectionRatio * 100).toInt()}% of season billings",
                            style = EventDeskTypography.labelSmall,
                            color = StatusEmerald
                        )
                    }
                }
                items(season.eventSnapshots, key = { "cli_${it.eventId}" }) { snap ->
                    GlassCard(
                        cornerRadius = 16.dp,
                        goldBorder = snap.clientBalanceDue > 0L,
                        onClick = { onOpenEvent(snap.eventId) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.eventTitle, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text(snap.quotation?.clientName ?: "Client", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                Text("Collected: ₹${if (privacyMasked) "••••" else snap.clientCollected}", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                CurrencyText(snap.clientBalanceDue, privacyMasked, EventDeskTypography.titleMedium, if (snap.clientBalanceDue > 0L) StatusAmber else StatusEmerald)
                                StatusPill(if (snap.clientBalanceDue > 0L) "DUE" else "CLEARED", if (snap.clientBalanceDue > 0L) StatusAmber else StatusEmerald, dotVisible = false)
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                        Text("Total Vendor Udhaari", style = EventDeskTypography.titleMedium, color = tokens.textMuted)
                        Spacer(Modifier.height(4.dp))
                        CurrencyText(season.totalVendorPayables, privacyMasked, EventDeskTypography.displayMedium, StatusCrimson)
                        Spacer(Modifier.height(4.dp))
                        Text("Across Catering, Stock, Lodging, Travels & Printing", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                    }
                }
                items(season.vendorPayableRows, key = { it.id }) { row ->
                    GlassCard(cornerRadius = 16.dp, goldBorder = row.balanceDue > 0L, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.vendorName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("${row.eventTitle} • ${row.sourceTag}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                if (row.penaltyDeducted > 0L) {
                                    Text("Penalty Adjusted: ₹${row.penaltyDeducted}", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                CurrencyText(row.balanceDue, privacyMasked, EventDeskTypography.titleMedium, if (row.balanceDue > 0L) StatusCrimson else StatusEmerald)
                                if (row.balanceDue > 0L) {
                                    TextButton(onClick = { payVendorTarget = Triple(row.eventId, row.vendorName, row.balanceDue) }) {
                                        Text("Pay Now", color = tokens.goldText, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    val isProfit = season.netProfitLoss >= 0L
                    GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressGoldRing(
                                progress = (season.profitMarginPercent / 100f).coerceIn(0f, 1f),
                                size = 84.dp,
                                strokeWidth = 8.dp,
                                centerTitle = "${"%.0f".format(season.profitMarginPercent)}%",
                                centerSubtitle = "Margin"
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Season Net Profit / Loss", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                                CurrencyText(season.netProfitLoss, privacyMasked, EventDeskTypography.displayMedium, if (isProfit) StatusEmerald else StatusCrimson)
                                Spacer(Modifier.height(4.dp))
                                Text("Bill ₹${if (privacyMasked) "•••" else season.totalReceivable} • Cost ₹${if (privacyMasked) "•••" else season.totalOperatingCost}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                        }
                    }
                }
                items(season.eventSnapshots, key = { "pnl_${it.eventId}" }) { snap ->
                    val isProfit = snap.netProfitLoss >= 0L
                    GlassCard(cornerRadius = 18.dp, goldBorder = true, contentPadding = PaddingValues(14.dp)) {
                        Text(snap.eventTitle, style = EventDeskTypography.titleMedium, color = tokens.goldText)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Lodging", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snap.lodgingVendorCost, privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary, compact = true)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Fleet", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snap.travelsVendorCost, privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary, compact = true)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net P&L", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(snap.netProfitLoss, privacyMasked, EventDeskTypography.labelLarge, if (isProfit) StatusEmerald else StatusCrimson, compact = true)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { onSyncLogisticsEvent(snap.eventId) }) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sync Logistics Costs", color = tokens.goldText)
                            }
                            TextButton(onClick = {
                                financeViewModel.syncSnapshotToEvent(snap, state.activeWorkspaceCode, onToast)
                            }) {
                                Text("Update Dashboard", color = StatusEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHandoverDialog && state.events.isNotEmpty()) {
        PettyCashHandoverDialog(
            events = state.events,
            defaultEventId = state.events.first().id,
            onDismiss = { showHandoverDialog = false },
            onSubmit = { evId, role, name, amt, notes ->
                financeViewModel.handOverPettyCash(evId, role.name, name, amt, notes, state.activeWorkspaceCode, onToast)
                showHandoverDialog = false
            }
        )
    }

    payVendorTarget?.let { (evId, vendorName, due) ->
        LedgerEntryDialog(
            defaultCategory = LedgerCategory.VENDOR_PAYMENT,
            defaultPartyName = vendorName,
            defaultAmount = due,
            dialogTitle = "Pay Vendor Udhaari",
            onDismiss = { payVendorTarget = null },
            onSubmit = { cat, party, amt, mode, note, photo ->
                financeViewModel.appendLedgerEntry(
                    eventId = evId,
                    partyType = "VENDOR",
                    partyId = party.lowercase().replace(" ", "_"),
                    partyName = party,
                    direction = "EXPENSE",
                    category = cat.name,
                    amount = amt,
                    paymentMode = mode.name,
                    referenceNote = note,
                    billPhotoUri = photo,
                    isOwner = true,
                    loggedByRole = "OWNER",
                    loggedByName = "Owner",
                    actor = state.activeWorkspaceCode,
                    onDone = onToast
                )
                payVendorTarget = null
            }
        )
    }

    if (showRecordPaymentDialog && state.events.isNotEmpty()) {
        val defaultEvId = state.events.first().id
        LedgerEntryDialog(
            defaultCategory = LedgerCategory.CLIENT_PAYMENT,
            defaultPartyName = "",
            defaultAmount = 0L,
            dialogTitle = "Record Payment",
            onDismiss = { showRecordPaymentDialog = false },
            onSubmit = { cat, party, amt, mode, note, photo ->
                val isIncome = cat == LedgerCategory.CLIENT_PAYMENT
                financeViewModel.appendLedgerEntry(
                    eventId = defaultEvId,
                    partyType = if (isIncome) "CLIENT" else "VENDOR",
                    partyId = party.lowercase().replace(" ", "_"),
                    partyName = party,
                    direction = if (isIncome) "INCOME" else "EXPENSE",
                    category = cat.name,
                    amount = amt,
                    paymentMode = mode.name,
                    referenceNote = note,
                    billPhotoUri = photo,
                    isOwner = true,
                    loggedByRole = "OWNER",
                    loggedByName = "Owner",
                    actor = state.activeWorkspaceCode,
                    onDone = onToast
                )
                showRecordPaymentDialog = false
            }
        )
    }

    viewingPhotoUri?.let { uri ->
        Dialog(onDismissRequest = { viewingPhotoUri = null }) {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bill Photo", style = EventDeskTypography.titleLarge, color = tokens.goldText)
                    IconButton(onClick = { viewingPhotoUri = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 420.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.chipFill),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Uploaded petty cash bill photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
