package com.example.feature.vendor

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.database.finance.LedgerEntryEntity
import com.example.core.database.stock.VendorCatalogItemEntity
import com.example.core.types.EventRecord
import com.example.feature.stock.domain.IncidentSeverity
import com.example.feature.stock.domain.VendorIncidentType
import com.example.feature.stock.domain.formatStockFullDate
import com.example.feature.stock.ui.AddUpdateVendorRateDialog
import com.example.feature.stock.ui.LogVendorIncidentDialog
import com.example.feature.stock.ui.SelectableMiniChip
import com.example.feature.stock.ui.StockDataState
import com.example.feature.stock.ui.StockViewModel
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatInr
import java.util.Locale

private enum class VendorProfileTab(val label: String) {
    RATE_CHART("Rate Chart & Price History"),
    DEALINGS("Dealings & Balance"),
    INCIDENTS("Faults / Incidents")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorProfileScreen(
    vendorId: String,
    stockState: StockDataState,
    stockViewModel: StockViewModel,
    allEvents: List<EventRecord>,
    ledgerEntries: List<LedgerEntryEntity>,
    isOwner: Boolean,
    privacyMasked: Boolean,
    activeActorCode: String,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    val vendor = stockState.vendorById(vendorId)

    val availableTabs = remember(isOwner) {
        if (isOwner) VendorProfileTab.entries
        else listOf(VendorProfileTab.RATE_CHART, VendorProfileTab.INCIDENTS)
    }
    var activeTab by remember(isOwner) {
        mutableStateOf(if (isOwner) VendorProfileTab.RATE_CHART else VendorProfileTab.INCIDENTS)
    }
    var showAddRateDialog by remember { mutableStateOf(false) }
    var editingCatalogItem by remember { mutableStateOf<VendorCatalogItemEntity?>(null) }
    var showLogIncidentDialog by remember { mutableStateOf(false) }
    var expandedHistoryItemId by remember { mutableStateOf<String?>(null) }
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }

    val eventNamesById = remember(allEvents) { allEvents.associate { it.id to it.title } }
    val catalogItems = remember(stockState.vendorCatalog, vendorId) { stockState.catalogForVendor(vendorId) }
    val priceHistory = remember(stockState.vendorPriceHistory, vendorId) { stockState.priceHistoryForVendor(vendorId) }
    val incidents = remember(stockState.vendorIncidents, vendorId) { stockState.incidentsForVendor(vendorId) }
    val vendorAllocations = remember(stockState.allocations, vendorId) { stockState.allocationsForVendor(vendorId) }

    val vendorLedger = remember(ledgerEntries, vendor?.id, vendor?.vendorName) {
        if (vendor == null) emptyList()
        else ledgerEntries.filter { entry ->
            entry.partyType == "VENDOR" && (
                entry.partyId == vendor.id ||
                    entry.partyName.equals(vendor.vendorName, ignoreCase = true)
                )
        }.sortedByDescending { it.timestamp }
    }

    val totalBilled = remember(vendorAllocations, vendorLedger) {
        val allocTotal = vendorAllocations.sumOf { (it.rentedQty.coerceAtLeast(0)) * it.agreedVendorRate }
        val ledgerBills = vendorLedger.filter { it.category == "VENDOR_BILL" && it.approvalStatus != "REJECTED" }.sumOf { it.amount }
        maxOf(allocTotal, ledgerBills)
    }
    val totalPaid = remember(vendorLedger) {
        vendorLedger.filter { it.category == "VENDOR_PAYMENT" && it.approvalStatus != "REJECTED" }.sumOf { it.amount }
    }
    val totalPenalties = remember(vendorLedger) {
        vendorLedger.filter { it.category == "VENDOR_PENALTY" && it.approvalStatus != "REJECTED" }.sumOf { it.amount }
    }
    val udhaariBalance = (totalBilled - totalPaid - totalPenalties).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("vendor_profile_screen")
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("vendor_profile_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Text(
                text = "Vendor Profile",
                style = EventDeskTypography.headlineLarge,
                color = tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        if (vendor == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Vendor not found.", style = EventDeskTypography.titleMedium, color = tokens.textMuted)
            }
        } else {

            val scoreColor = when {
                vendor.reliabilityScore >= 4.2 -> StatusEmerald
                vendor.reliabilityScore >= 3.0 -> StatusAmber
                else -> StatusCrimson
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card
                item {
                    GlassCard(cornerRadius = 22.dp, strong = true, goldBorder = vendor.isBackupVendor, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vendor.vendorName, style = EventDeskTypography.displayMedium, color = tokens.textPrimary)
                                Text(
                                    text = if (isOwner) "${vendor.category} • Credit ${vendor.defaultCreditDays}d" else vendor.category,
                                    style = EventDeskTypography.labelMedium,
                                    color = StatusEmerald
                                )
                                if (vendor.address.isNotBlank()) {
                                    Text(vendor.address, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                            }
                            if (vendor.phone.isNotBlank()) {
                                Button(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${vendor.phone.trim()}"))
                                        runCatching { context.startActivity(intent) }
                                            .onFailure { onToast("Unable to open dialer") }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusEmerald,
                                        contentColor = Color(0xFF061B12)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.height(48.dp).testTag("vendor_call_button")
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call ${vendor.vendorName}", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (vendor.isBackupVendor) {
                                StatusPill(
                                    label = "Backup Vendor${if (!vendor.backupForCategory.isNullOrBlank()) " • ${vendor.backupForCategory}" else ""}",
                                    color = tokens.goldAccent,
                                    dotVisible = false
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = scoreColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = scoreColor, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${vendor.totalDealsCount} Deals • ${vendor.totalFaultsCount} Faults • ${String.format(Locale.US, "%.1f", vendor.reliabilityScore)} ★",
                                        style = EventDeskTypography.labelLarge,
                                        color = scoreColor
                                    )
                                }
                            }
                        }

                        if (vendor.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(vendor.notes, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                        }
                    }
                }

                // Segmented tabs
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableTabs) { tab ->
                            SelectableMiniChip(
                                label = tab.label,
                                selected = activeTab == tab,
                                onClick = { activeTab = tab }
                            )
                        }
                    }
                }

                when (activeTab) {
                    VendorProfileTab.RATE_CHART -> {
                        if (!isOwner) {
                            item {
                                GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(24.dp))
                                        Column {
                                            Text("Restricted to Owner", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                                            Text("Vendor rate charts and historical pricing are visible only to the Owner workspace.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Vendor Rate Chart (${catalogItems.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                                    GoldPrimaryButton(
                                        text = "+ Add Rate",
                                        onClick = { showAddRateDialog = true },
                                        modifier = Modifier.testTag("add_vendor_rate_button")
                                    )
                                }
                            }

                            if (catalogItems.isEmpty()) {
                                item {
                                    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                                        Text("No rate items tracked yet. Add rates manually or assign this vendor to an event challan.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                                    }
                                }
                            }

                            items(catalogItems, key = { it.id }) { catItem ->
                                val itemHistory = priceHistory.filter { it.catalogItemId == catItem.id }
                                val isExpanded = expandedHistoryItemId == catItem.id
                                val prev = catItem.previousRate
                                val diff = if (prev != null) catItem.currentRate - prev else 0.0
                                val trendLabel = when {
                                    prev == null -> "New Rate"
                                    diff > 0.0 -> "▲ +${formatInr(diff.toLong(), privacyMasked)}"
                                    diff < 0.0 -> "▼ -${formatInr(kotlin.math.abs(diff.toLong()), privacyMasked)}"
                                    else -> "Unchanged"
                                }
                                val trendColor = when {
                                    prev == null -> tokens.goldAccent
                                    diff > 0.0 -> StatusCrimson
                                    diff < 0.0 -> StatusEmerald
                                    else -> tokens.textMuted
                                }

                                GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(catItem.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                            Text("Unit: ${catItem.unit}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        }
                                        StatusPill(label = trendLabel, color = trendColor, dotVisible = false)
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Current Rate: ${formatInr(catItem.currentRate.toLong(), privacyMasked)} (${formatStockFullDate(catItem.currentRateDate)})",
                                        style = EventDeskTypography.labelLarge,
                                        color = tokens.goldText
                                    )
                                    if (prev != null && catItem.previousRateDate != null) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "Previous Rate: ${formatInr(prev.toLong(), privacyMasked)} (${formatStockFullDate(catItem.previousRateDate)})",
                                            style = EventDeskTypography.labelSmall,
                                            color = tokens.textMuted
                                        )
                                    }
                                    if (catItem.notes.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(catItem.notes, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = {
                                                expandedHistoryItemId = if (isExpanded) null else catItem.id
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = tokens.glassFill,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.History, contentDescription = null, tint = tokens.textMuted, modifier = Modifier.size(14.dp))
                                                Text("History (${itemHistory.size})", style = EventDeskTypography.labelSmall, color = tokens.textPrimary)
                                                Icon(
                                                    if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = null,
                                                    tint = tokens.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { editingCatalogItem = catItem }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Update rate for ${catItem.itemName}", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    stockViewModel.deleteVendorCatalogItem(catItem.id, activeActorCode) {
                                                        onToast("Removed rate for ${catItem.itemName}")
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete rate", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp)
                                                .background(tokens.glassFill, RoundedCornerShape(12.dp))
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (itemHistory.isEmpty()) {
                                                Text("No historical changes logged.", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            } else {
                                                itemHistory.forEach { h ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = formatStockFullDate(h.effectiveDate),
                                                                style = EventDeskTypography.labelSmall,
                                                                color = tokens.textPrimary
                                                            )
                                                            val srcLabel = if (h.source == "EVENT_CHALLAN") "Event Order" else "Manual Update"
                                                            Text(
                                                                text = if (h.note.isNotBlank()) "$srcLabel • ${h.note}" else srcLabel,
                                                                style = EventDeskTypography.labelSmall,
                                                                color = tokens.textMuted,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        CurrencyText(h.rate.toLong(), privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    VendorProfileTab.DEALINGS -> {
                        if (isOwner) {
                            item {
                                GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("Total Billed", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(totalBilled, privacyMasked, EventDeskTypography.titleLarge, tokens.textPrimary)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Paid", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(totalPaid, privacyMasked, EventDeskTypography.titleLarge, StatusEmerald)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Udhaari Balance", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                            CurrencyText(udhaariBalance, privacyMasked, EventDeskTypography.titleLarge, if (udhaariBalance > 0) StatusCrimson else StatusEmerald)
                                        }
                                    }
                                    if (totalPenalties > 0L) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Damage penalties adjusted: ${formatInr(totalPenalties, privacyMasked)}",
                                            style = EventDeskTypography.labelSmall,
                                            color = StatusAmber
                                        )
                                    }
                                }
                            }

                            item {
                                Text("Event Allocations (${vendorAllocations.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                            }

                            if (vendorAllocations.isEmpty()) {
                                item {
                                    GlassCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                                        Text("No event rental orders linked to this vendor yet.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                                    }
                                }
                            } else {
                                items(vendorAllocations, key = { it.id }) { alloc ->
                                    val eventName = eventNamesById[alloc.eventId] ?: "Event"
                                    val amt = alloc.rentedQty.coerceAtLeast(0) * alloc.agreedVendorRate
                                    GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(alloc.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                                Text("$eventName • ${formatStockFullDate(alloc.eventDate)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                                Text("Qty: ${alloc.rentedQty} • Status: ${alloc.status.replace('_', ' ')}", style = EventDeskTypography.labelSmall, color = StatusAmber)
                                            }
                                            CurrencyText(amt, privacyMasked, EventDeskTypography.titleMedium, tokens.goldText)
                                        }
                                    }
                                }
                            }

                            if (vendorLedger.isNotEmpty()) {
                                item {
                                    Text("Payments & Bills (${vendorLedger.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                                }
                                items(vendorLedger, key = { it.id }) { entry ->
                                    val isPayment = entry.category == "VENDOR_PAYMENT"
                                    GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.category.replace('_', ' '), style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                                Text(
                                                    text = "${formatStockFullDate(entry.timestamp)} • ${entry.paymentMode}${if (entry.referenceNote.isNotBlank()) " • ${entry.referenceNote}" else ""}",
                                                    style = EventDeskTypography.labelSmall,
                                                    color = tokens.textMuted
                                                )
                                            }
                                            CurrencyText(
                                                entry.amount,
                                                privacyMasked,
                                                EventDeskTypography.titleMedium,
                                                if (isPayment) StatusEmerald else StatusCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    VendorProfileTab.INCIDENTS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Faults & Incidents (${incidents.size})", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                                GoldPrimaryButton(
                                    text = "+ Log Incident",
                                    onClick = { showLogIncidentDialog = true },
                                    leadingContent = {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("log_incident_button")
                                )
                            }
                        }

                        if (incidents.isEmpty()) {
                            item {
                                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
                                    Text("No faults or delays recorded for this vendor. Reliability score is 5.0 ★.", style = EventDeskTypography.bodyMedium, color = StatusEmerald)
                                }
                            }
                        }

                        items(incidents, key = { it.id }) { incident ->
                            val sev = runCatching { IncidentSeverity.valueOf(incident.severity) }.getOrDefault(IncidentSeverity.MEDIUM)
                            val typeLabel = runCatching { VendorIncidentType.valueOf(incident.incidentType).label }.getOrDefault(incident.incidentType.replace('_', ' '))
                            val sevColor = when (sev) {
                                IncidentSeverity.LOW -> StatusAmber
                                IncidentSeverity.MEDIUM -> Color(0xFFFF8C42)
                                IncidentSeverity.HIGH -> StatusCrimson
                            }
                            GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ReportProblem, contentDescription = null, tint = sevColor, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(typeLabel, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                        val evLabel = incident.eventId?.let { eventNamesById[it] }
                                        Text(
                                            text = if (evLabel != null) "${formatStockFullDate(incident.incidentDate)} • $evLabel" else formatStockFullDate(incident.incidentDate),
                                            style = EventDeskTypography.labelSmall,
                                            color = tokens.textMuted
                                        )
                                    }
                                    StatusPill(label = sev.label, color = sevColor, dotVisible = false)
                                    if (isOwner) {
                                        IconButton(
                                            onClick = {
                                                stockViewModel.deleteVendorIncident(incident.id, vendor.id, activeActorCode) {
                                                    onToast("Deleted incident & recalculated score")
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete incident", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(incident.description, style = EventDeskTypography.bodyMedium, color = tokens.textPrimary)
                                if (!incident.photoUri.isNullOrBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    AsyncImage(
                                        model = incident.photoUri,
                                        contentDescription = "Incident photo evidence",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { previewPhotoUri = incident.photoUri }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isOwner && (showAddRateDialog || editingCatalogItem != null)) {
        AddUpdateVendorRateDialog(
            existing = editingCatalogItem,
            onSave = { itemName, unit, newRate, note ->
                stockViewModel.upsertVendorRate(
                    vendorId = vendorId,
                    itemName = itemName,
                    unit = unit,
                    newRate = newRate,
                    source = "MANUAL_UPDATE",
                    eventId = null,
                    note = note,
                    actor = activeActorCode,
                    existingCatalogId = editingCatalogItem?.id
                ) {
                    onToast(if (editingCatalogItem == null) "Added rate for $itemName" else "Updated rate for $itemName")
                }
                showAddRateDialog = false
                editingCatalogItem = null
            },
            onDismiss = {
                showAddRateDialog = false
                editingCatalogItem = null
            }
        )
    }

    if (showLogIncidentDialog) {
        LogVendorIncidentDialog(
            events = allEvents,
            onSave = { eventId, type, severity, desc, photoUri ->
                stockViewModel.logVendorIncident(
                    vendorId = vendorId,
                    eventId = eventId,
                    incidentType = type,
                    severity = severity,
                    description = desc,
                    photoUri = photoUri,
                    actor = activeActorCode
                ) {
                    onToast("Incident logged & reliability updated")
                }
                showLogIncidentDialog = false
            },
            onDismiss = { showLogIncidentDialog = false }
        )
    }

    previewPhotoUri?.let { uri ->
        Dialog(
            onDismissRequest = { previewPhotoUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewPhotoUri = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Evidence photo full view",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                )
                IconButton(
                    onClick = { previewPhotoUri = null },
                    modifier = Modifier.align(Alignment.TopEnd).padding(20.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = Color.White)
                }
            }
        }
    }
}
