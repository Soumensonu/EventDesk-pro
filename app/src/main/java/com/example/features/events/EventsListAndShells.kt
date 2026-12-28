package com.example.features.events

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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.types.ModuleId
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.features.dashboard.EventFeedCard
import com.example.features.workspace.EventDeskUiState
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
fun EventsListScreen(
    state: EventDeskUiState,
    onOpenEvent: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    var query by remember { mutableStateOf("") }
    val filtered = state.events.filter {
        query.isBlank() ||
            it.title.contains(query, ignoreCase = true) ||
            it.venue.contains(query, ignoreCase = true) ||
            it.categoryLabel.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("All Events (${state.events.size})", style = EventDeskTypography.displayMedium, color = tokens.textPrimary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search wedding, venue, corporate...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.id }) { event ->
            EventFeedCard(
                event = event,
                privacyMasked = state.prefs.privacyMasked || !state.isOwner,
                enabledGlobalModules = state.enabledGlobalModules,
                onClick = { onOpenEvent(event.id) }
            )
        }
    }
}

@Composable
fun StockShellScreen(
    state: EventDeskUiState,
    onOpenModuleStudio: () -> Unit
) {
    val tokens = EventDeskTokens.current
    val godownEnabled = ModuleId.GODOWN_STOCK in state.enabledGlobalModules

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Godown & Stock", style = EventDeskTypography.displayMedium, color = tokens.textPrimary)
            Text("Inventory & double-booking tracker", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
        }

        if (!godownEnabled) {
            item {
                GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Own Godown Stock is hidden", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    Text("Enable it anytime in Business Module Studio — saved inventory records are never deleted.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onOpenModuleStudio) {
                        Text("Open Module Studio", color = tokens.goldText)
                    }
                }
            }
        } else {
            item {
                GlassCard(cornerRadius = 18.dp, goldBorder = true, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("1 Date Clash Flagged", style = EventDeskTypography.titleMedium, color = StatusCrimson)
                            Text("Brass Chafing Dish Lids • 24 Dec overlap", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                        }
                        StatusPill(label = "ALERT", color = StatusCrimson, dotVisible = false)
                    }
                }
            }

            val items = listOf(
                Triple("Round Brass Chafing Set (8L)", "65 Owned • 52 Dispatched", "13 Available"),
                Triple("Ivory German Hangar Canopy", "4 Bays • 4 Reserved", "0 Available"),
                Triple("Chiavari Gold Banquet Chairs", "600 Owned • 480 Booked", "120 Available"),
                Triple("Warm Par-Can LED Truss Kit", "36 Units • 28 On Site", "8 Available")
            )
            items(items) { (name, counts, avail) ->
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text(counts, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        StatusPill(
                            label = avail,
                            color = if (avail.startsWith("0")) StatusAmber else StatusEmerald,
                            dotVisible = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LedgerShellScreen(
    state: EventDeskUiState,
    onApprovePettyCash: (String) -> Unit,
    logisticsState: LogisticsDataState? = null,
    onSyncLogisticsEvent: (String) -> Unit = {}
) {
    val tokens = EventDeskTokens.current
    val pendingBills = state.pettyCash.filter { !it.isCredit && !it.approved }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Ledger & Approvals", style = EventDeskTypography.displayMedium, color = tokens.textPrimary)
            Text("Live petty cash approvals, P&L & season cashflow", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
        }
        item {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Client Balance Receivable", style = EventDeskTypography.titleMedium, color = tokens.textMuted)
                }
                Spacer(Modifier.height(6.dp))
                CurrencyText(state.totalClientDues, state.prefs.privacyMasked, EventDeskTypography.displayMedium, tokens.goldText)
            }
        }
        if (logisticsState != null && state.isOwner && state.events.isNotEmpty()) {
            item {
                Text("Logistics, Fleet & Printing P&L", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
            }
            items(state.events, key = { "pnl_${it.id}" }) { ev ->
                val summary = logisticsState.financeSummaryForEvent(ev.id)
                if (summary.lodgingTotal > 0L || summary.travelsTotal > 0L || summary.printingVendorTotal > 0L || summary.printingClientTotal > 0L) {
                    GlassCard(cornerRadius = 18.dp, goldBorder = true, contentPadding = PaddingValues(14.dp)) {
                        Text(ev.title, style = EventDeskTypography.titleMedium, color = tokens.goldText)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Lodging", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(summary.lodgingTotal, state.prefs.privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary, compact = true)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Fleet", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(summary.travelsTotal, state.prefs.privacyMasked, EventDeskTypography.labelLarge, tokens.textPrimary, compact = true)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Print Margin", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(summary.printingProfit, state.prefs.privacyMasked, EventDeskTypography.labelLarge, StatusEmerald, compact = true)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        GoldPrimaryButton(
                            text = "Sync to Event Finance / Client Bill",
                            onClick = { onSyncLogisticsEvent(ev.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item {
            Text(
                text = "Petty Cash Approvals (${pendingBills.size})",
                style = EventDeskTypography.titleLarge,
                color = tokens.textPrimary
            )
        }
        if (pendingBills.isEmpty()) {
            item {
                GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("All field bills are cleared & approved!", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    }
                }
            }
        } else {
            items(pendingBills, key = { it.id }) { bill ->
                GlassCard(cornerRadius = 16.dp, goldBorder = true, contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bill.title, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("${bill.supervisorRole.title} • ${bill.createdAtLabel}", style = EventDeskTypography.labelMedium, color = tokens.textMuted)
                        }
                        CurrencyText(
                            amount = bill.amount,
                            privacyMasked = state.prefs.privacyMasked,
                            style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = StatusAmber
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onApprovePettyCash(bill.id) }) {
                            Text("Approve Bill ✓", color = StatusEmerald, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
