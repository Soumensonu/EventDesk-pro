package com.example.feature.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.pdf.ReportPdfGenerator
import com.example.core.pdf.ReportPdfSection
import com.example.core.types.EventRecord
import com.example.feature.finance.domain.SeasonFinanceSummary
import com.example.feature.finance.ui.FinanceDataState
import com.example.feature.maintenance.MaintenanceCategory
import com.example.feature.maintenance.OpsDataState
import com.example.feature.maintenance.formatOpsDate
import com.example.feature.stock.ui.StockDataState
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.ObsidianBgTop
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatInr
import java.util.Calendar
import java.util.Locale

private enum class ReportTab(val label: String) {
    PROFIT_LOSS("Profit & Loss"),
    UDHAARI("Udhaari"),
    STOCK_ROI("Stock & ROI"),
    MAINTENANCE("Maintenance"),
    VENDOR_CRM("Vendor Reliability")
}

private enum class DateRangeFilter(val label: String) {
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_QUARTER("This Quarter"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time")
}

private fun rangeBounds(filter: DateRangeFilter): Pair<Long, Long> {
    if (filter == DateRangeFilter.ALL_TIME) return 0L to Long.MAX_VALUE
    val cal = Calendar.getInstance()
    val endMs: Long
    val startMs: Long
    when (filter) {
        DateRangeFilter.THIS_MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
            startMs = cal.timeInMillis
            cal.add(Calendar.MONTH, 1); endMs = cal.timeInMillis
        }
        DateRangeFilter.LAST_MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
            endMs = cal.timeInMillis
            cal.add(Calendar.MONTH, -1); startMs = cal.timeInMillis
        }
        DateRangeFilter.THIS_QUARTER -> {
            val qStartMonth = (cal.get(Calendar.MONTH) / 3) * 3
            cal.set(Calendar.MONTH, qStartMonth); cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            startMs = cal.timeInMillis
            cal.add(Calendar.MONTH, 3); endMs = cal.timeInMillis
        }
        DateRangeFilter.THIS_YEAR -> {
            cal.set(Calendar.MONTH, 0); cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            startMs = cal.timeInMillis
            cal.add(Calendar.YEAR, 1); endMs = cal.timeInMillis
        }
        DateRangeFilter.ALL_TIME -> return 0L to Long.MAX_VALUE
    }
    return startMs to endMs
}

@Composable
fun ReportsCenterScreen(
    allEvents: List<EventRecord>,
    seasonFinance: SeasonFinanceSummary,
    financeState: FinanceDataState,
    stockState: StockDataState,
    opsState: OpsDataState,
    isOwner: Boolean,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val tokens = EventDeskTokens.current
    val context = LocalContext.current

    if (!isOwner) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.backgroundBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(22.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(10.dp))
                Text("Owner-Only Reports Center", style = EventDeskTypography.headlineLarge, color = tokens.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text("Profit & Loss, Udhaari ledgers, stock ROI, and exportable business reports are restricted to the Owner workspace.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton(text = "Go Back", onClick = onBack, modifier = Modifier.fillMaxWidth())
            }
        }
        return
    }

    var activeTab by remember { mutableStateOf(ReportTab.PROFIT_LOSS) }
    var dateRange by remember { mutableStateOf(DateRangeFilter.ALL_TIME) }
    var selectedEventId by remember { mutableStateOf<String?>(null) }
    var selectedClient by remember { mutableStateOf<String?>(null) }
    var selectedVendorId by remember { mutableStateOf<String?>(null) }
    var selectedMaintCategory by remember { mutableStateOf<String?>(null) }

    val (rangeStart, rangeEnd) = remember(dateRange) { rangeBounds(dateRange) }
    val eventById = remember(allEvents) { allEvents.associateBy { it.id } }

    val filteredSnapshots = remember(seasonFinance.eventSnapshots, selectedEventId, selectedClient) {
        seasonFinance.eventSnapshots.filter { snap ->
            val ev = eventById[snap.eventId]
            (selectedEventId == null || snap.eventId == selectedEventId) &&
                (selectedClient == null || ev?.clientName.equals(selectedClient, ignoreCase = true))
        }
    }

    val filteredVendorRows = remember(seasonFinance.vendorPayableRows, selectedEventId, selectedVendorId) {
        val vName = stockState.vendors.firstOrNull { it.id == selectedVendorId }?.vendorName
        seasonFinance.vendorPayableRows.filter { row ->
            (selectedEventId == null || row.eventId == selectedEventId) &&
                (vName == null || row.vendorName.equals(vName, ignoreCase = true))
        }
    }

    val filteredMaintenance = remember(opsState.maintenanceRecords, rangeStart, rangeEnd, selectedMaintCategory) {
        opsState.maintenanceRecords.filter { rec ->
            val dt = rec.completedDate ?: rec.sentDate
            val inRange = dt in rangeStart..rangeEnd
            inRange && (selectedMaintCategory == null || rec.category == selectedMaintCategory)
        }
    }

    val filteredVendors = remember(stockState.vendors, selectedVendorId) {
        if (selectedVendorId == null) stockState.vendors
        else stockState.vendors.filter { it.id == selectedVendorId }
    }

    val overheadExpense = remember(financeState.ledgerEntries, rangeStart, rangeEnd) {
        financeState.ledgerEntries
            .filter {
                it.eventId == "GLOBAL_OVERHEAD" &&
                    it.approvalStatus == "APPROVED" &&
                    it.direction == "EXPENSE" &&
                    it.timestamp in rangeStart..rangeEnd
            }
            .sumOf { it.amount }
    }

    val totalReceivable = filteredSnapshots.sumOf { it.grandClientReceivable }
    val totalCollected = filteredSnapshots.sumOf { it.clientCollected }
    val totalOpCost = filteredSnapshots.sumOf { it.totalOperatingCost } + if (selectedEventId == null && selectedClient == null) overheadExpense else 0L
    val totalProfit = totalReceivable - totalOpCost
    val totalClientDue = (totalReceivable - totalCollected).coerceAtLeast(0L)
    val totalVendorDue = filteredVendorRows.sumOf { it.balanceDue }
    val totalMaintSpent = filteredMaintenance.filter { it.status == "COMPLETED" }.sumOf { it.actualCost }.toLong()

    fun buildPdfPayload(): Triple<List<Pair<String, String>>, List<ReportPdfSection>, String> {
        val filterSummary = buildString {
            selectedEventId?.let { id -> append("Event: ${eventById[id]?.title ?: id}  •  ") }
            selectedClient?.let { append("Client: $it  •  ") }
            selectedVendorId?.let { id -> append("Vendor: ${stockState.vendorById(id)?.vendorName ?: id}  •  ") }
            selectedMaintCategory?.let { append("Category: ${it.replace('_', ' ')}") }
        }.trimEnd(' ', '•')

        return when (activeTab) {
            ReportTab.PROFIT_LOSS -> Triple(
                listOf(
                    "Receivable" to formatInr(totalReceivable),
                    "Operating Cost" to formatInr(totalOpCost),
                    "Net P&L" to formatInr(totalProfit),
                    "Overhead" to formatInr(overheadExpense)
                ),
                listOf(
                    ReportPdfSection(
                        "Event-Wise Profit & Loss",
                        filteredSnapshots.map { s ->
                            "${s.eventTitle} (Bill ${formatInr(s.grandClientReceivable)} • Cost ${formatInr(s.totalOperatingCost)})" to formatInr(s.netProfitLoss)
                        }
                    ),
                    ReportPdfSection(
                        "Monthly Maintenance & Overhead",
                        listOf("Approved Maintenance & Overhead Spend" to formatInr(overheadExpense))
                    )
                ),
                filterSummary
            )
            ReportTab.UDHAARI -> Triple(
                listOf(
                    "Client Due" to formatInr(totalClientDue),
                    "Collected" to formatInr(totalCollected),
                    "Vendor Due" to formatInr(totalVendorDue)
                ),
                listOf(
                    ReportPdfSection(
                        "Client Receivables (Udhaari)",
                        filteredSnapshots.map { s ->
                            "${s.eventTitle} (Paid ${formatInr(s.clientCollected)})" to formatInr(s.clientBalanceDue)
                        }
                    ),
                    ReportPdfSection(
                        "Vendor Payables (Udhaari)",
                        filteredVendorRows.map { r ->
                            "${r.vendorName} • ${r.eventTitle} (${r.sourceTag})" to formatInr(r.balanceDue)
                        }
                    )
                ),
                filterSummary
            )
            ReportTab.STOCK_ROI -> {
                val lowStock = stockState.inventory.filter { it.stockType == "ONE_TIME_CONSUMABLE" && it.lowStockThreshold > 0 && it.totalOwnQty <= it.lowStockThreshold }
                Triple(
                    listOf(
                        "Reusable" to "${stockState.inventory.count { it.stockType != "ONE_TIME_CONSUMABLE" }}",
                        "Disposable / Fuel" to "${stockState.inventory.count { it.stockType == "ONE_TIME_CONSUMABLE" }}",
                        "Low Stock" to "${lowStock.size}"
                    ),
                    listOf(
                        ReportPdfSection(
                            "Reusable Items Usage & ROI",
                            stockState.inventory.filter { it.stockType != "ONE_TIME_CONSUMABLE" }.map { it ->
                                "${it.itemName} (Events: ${it.totalEventsUsed}, Trips: ${it.cumulativeDispatchedQty})" to if (it.totalRevenueEarned > 0) "ROI ${formatInr(it.totalRevenueEarned.toLong())}" else "Own ${it.totalOwnQty} ${it.unit}"
                            }
                        ),
                        ReportPdfSection(
                            "Low-Stock Disposable / Fuel",
                            lowStock.map { "${it.itemName} (Min ${it.lowStockThreshold})" to "${it.totalOwnQty} ${it.unit}" }
                        )
                    ),
                    filterSummary
                )
            }
            ReportTab.MAINTENANCE -> Triple(
                listOf(
                    "Tickets" to "${filteredMaintenance.size}",
                    "In Service" to "${filteredMaintenance.count { it.status == "IN_SERVICE" }}",
                    "Completed Spend" to formatInr(totalMaintSpent)
                ),
                listOf(
                    ReportPdfSection(
                        "Maintenance & Servicing Expenses",
                        filteredMaintenance.map { r ->
                            "${r.itemName} (×${r.quantity}) • ${r.serviceType.replace('_', ' ')} • ${r.status}" to formatInr((if (r.actualCost > 0) r.actualCost else r.estimatedCost).toLong())
                        }
                    )
                ),
                filterSummary
            )
            ReportTab.VENDOR_CRM -> Triple(
                listOf(
                    "Vendors" to "${filteredVendors.size}",
                    "Backup Vendors" to "${filteredVendors.count { it.isBackupVendor }}",
                    "Total Faults" to "${filteredVendors.sumOf { it.totalFaultsCount }}"
                ),
                listOf(
                    ReportPdfSection(
                        "Vendor Reliability & Fault Summary",
                        filteredVendors.sortedByDescending { it.reliabilityScore }.map { v ->
                            "${v.vendorName} (${v.category})${if (v.isBackupVendor) " [Backup]" else ""}" to "${String.format(Locale.US, "%.1f", v.reliabilityScore)} ★ • ${v.totalDealsCount}D/${v.totalFaultsCount}F"
                        }
                    )
                ),
                filterSummary
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("reports_center_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Reports Center", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text("Filter insights & export in ${shareLanguage.englishName}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 5 Report Tabs
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportTab.entries) { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(50),
                            color = if (selected) tokens.goldAccent else tokens.chipFill,
                            border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                tab.label,
                                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) ObsidianBgTop else tokens.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Filter Bar
            item {
                GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EventDeskDropdownField(
                                label = "Date Range",
                                selectedText = dateRange.label,
                                options = DateRangeFilter.entries,
                                optionLabel = { it.label },
                                onSelect = { dateRange = it },
                                modifier = Modifier.weight(1f),
                                testTag = "report_date_range_dropdown"
                            )
                            val evOpts = listOf<String?>(null) + allEvents.map { it.id }
                            EventDeskDropdownField(
                                label = "Event",
                                selectedText = selectedEventId?.let { eventById[it]?.title } ?: "All Events",
                                options = evOpts,
                                optionLabel = { id -> id?.let { eventById[it]?.title } ?: "All Events" },
                                onSelect = { selectedEventId = it },
                                modifier = Modifier.weight(1f),
                                testTag = "report_event_dropdown"
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (activeTab) {
                                ReportTab.MAINTENANCE -> {
                                    val catOpts = listOf<String?>(null) + MaintenanceCategory.entries.map { it.name }
                                    EventDeskDropdownField(
                                        label = "Category",
                                        selectedText = selectedMaintCategory?.let { runCatching { MaintenanceCategory.valueOf(it).label }.getOrDefault(it) } ?: "All Categories",
                                        options = catOpts,
                                        optionLabel = { c -> c?.let { runCatching { MaintenanceCategory.valueOf(it).label }.getOrDefault(it) } ?: "All Categories" },
                                        onSelect = { selectedMaintCategory = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ReportTab.VENDOR_CRM, ReportTab.UDHAARI -> {
                                    val vOpts = listOf<String?>(null) + stockState.vendors.map { it.id }
                                    EventDeskDropdownField(
                                        label = "Vendor",
                                        selectedText = selectedVendorId?.let { stockState.vendorById(it)?.vendorName } ?: "All Vendors",
                                        options = vOpts,
                                        optionLabel = { id -> id?.let { stockState.vendorById(it)?.vendorName } ?: "All Vendors" },
                                        onSelect = { selectedVendorId = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                else -> {
                                    val clientNames = listOf<String?>(null) + allEvents.map { it.clientName }.distinct()
                                    EventDeskDropdownField(
                                        label = "Client",
                                        selectedText = selectedClient ?: "All Clients",
                                        options = clientNames,
                                        optionLabel = { it ?: "All Clients" },
                                        onSelect = { selectedClient = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Owner-only visual charts inside P&L tab (masked under Privacy Eye)
            if (isOwner && activeTab == ReportTab.PROFIT_LOSS) {
                item {
                    val buckets = remember(financeState.ledgerEntries, totalReceivable, totalOpCost, totalCollected) {
                        com.example.ui.components.buildLast6MonthsBuckets(
                            ledgerEntries = financeState.ledgerEntries,
                            fallbackTotalRevenue = totalReceivable,
                            fallbackTotalExpense = totalOpCost,
                            fallbackTotalCollected = totalCollected
                        )
                    }
                    com.example.ui.components.MonthlyRevenueExpenseChartCard(
                        isOwner = isOwner,
                        privacyMasked = privacyMasked,
                        buckets = buckets,
                        totalBooked = totalReceivable
                    )
                }
                item {
                    com.example.ui.components.ProfitMarginRingCard(
                        isOwner = isOwner,
                        privacyMasked = privacyMasked,
                        collected = totalCollected,
                        pendingDues = totalClientDue,
                        netProfit = totalProfit,
                        totalBooked = totalReceivable,
                        totalExpense = totalOpCost
                    )
                }
            }

            // Export PDF & WhatsApp Buttons
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldPrimaryButton(
                        text = "Export PDF",
                        onClick = {
                            runCatching {
                                val (kpis, sections, filterNote) = buildPdfPayload()
                                val file = ReportPdfGenerator.generateReportPdf(
                                    context = context,
                                    businessName = "EventDesk Pro",
                                    reportTitle = activeTab.label,
                                    periodLabel = dateRange.label,
                                    filterSummary = filterNote,
                                    kpis = kpis,
                                    sections = sections,
                                    language = shareLanguage
                                )
                                ReportPdfGenerator.sharePdf(context, file, "${activeTab.label} Report")
                            }.onFailure { onToast("Unable to generate PDF") }
                        },
                        leadingContent = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color(0xFF0B0F1A), modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f).testTag("report_export_pdf_button")
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val (kpis, sections, filterNote) = buildPdfPayload()
                                val file = ReportPdfGenerator.generateReportPdf(
                                    context = context,
                                    businessName = "EventDesk Pro",
                                    reportTitle = activeTab.label,
                                    periodLabel = dateRange.label,
                                    filterSummary = filterNote,
                                    kpis = kpis,
                                    sections = sections,
                                    language = shareLanguage
                                )
                                val summary = kpis.joinToString(" • ") { "${it.first}: ${it.second}" }
                                ReportPdfGenerator.sharePdfViaWhatsApp(context, file, "${activeTab.label} (${dateRange.label})", summary)
                            }.onFailure { onToast("Unable to share PDF") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("report_whatsapp_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", color = StatusEmerald, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Active Report Content
            when (activeTab) {
                ReportTab.PROFIT_LOSS -> {
                    item {
                        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Total Bill", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(totalReceivable, privacyMasked, EventDeskTypography.titleLarge, tokens.textPrimary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Total Cost", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(totalOpCost, privacyMasked, EventDeskTypography.titleLarge, StatusAmber)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Net P&L", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(totalProfit, privacyMasked, EventDeskTypography.titleLarge, if (totalProfit >= 0) StatusEmerald else StatusCrimson)
                                }
                            }
                            if (overheadExpense > 0L) {
                                Spacer(Modifier.height(6.dp))
                                Text("Includes approved Overhead & Maintenance: ${formatInr(overheadExpense, privacyMasked)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                        }
                    }
                    items(filteredSnapshots, key = { it.eventId }) { snap ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(snap.eventTitle, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("Bill: ${formatInr(snap.grandClientReceivable, privacyMasked)} • Cost: ${formatInr(snap.totalOperatingCost, privacyMasked)}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                CurrencyText(snap.netProfitLoss, privacyMasked, EventDeskTypography.titleMedium, if (snap.netProfitLoss >= 0) StatusEmerald else StatusCrimson)
                            }
                        }
                    }
                }

                ReportTab.UDHAARI -> {
                    item {
                        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Client Due", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(totalClientDue, privacyMasked, EventDeskTypography.titleLarge, if (totalClientDue > 0) StatusCrimson else StatusEmerald)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Vendor Due", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(totalVendorDue, privacyMasked, EventDeskTypography.titleLarge, if (totalVendorDue > 0) StatusAmber else StatusEmerald)
                                }
                            }
                        }
                    }
                    item { Text("Client Receivables", style = EventDeskTypography.titleMedium, color = tokens.goldText) }
                    items(filteredSnapshots, key = { "cl_${it.eventId}" }) { snap ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(snap.eventTitle, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("Collected: ${formatInr(snap.clientCollected, privacyMasked)}", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                }
                                CurrencyText(snap.clientBalanceDue, privacyMasked, EventDeskTypography.titleMedium, if (snap.clientBalanceDue > 0) StatusCrimson else StatusEmerald)
                            }
                        }
                    }
                    item { Text("Vendor Payables", style = EventDeskTypography.titleMedium, color = tokens.goldText) }
                    items(filteredVendorRows, key = { "vd_${it.id}" }) { row ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.vendorName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("${row.eventTitle} • ${row.sourceTag}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                CurrencyText(row.balanceDue, privacyMasked, EventDeskTypography.titleMedium, if (row.balanceDue > 0) StatusAmber else StatusEmerald)
                            }
                        }
                    }
                }

                ReportTab.STOCK_ROI -> {
                    val lowStock = stockState.inventory.filter { it.stockType == "ONE_TIME_CONSUMABLE" && it.lowStockThreshold > 0 && it.totalOwnQty <= it.lowStockThreshold }
                    item {
                        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Reusable Items", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text("${stockState.inventory.count { it.stockType != "ONE_TIME_CONSUMABLE" }}", style = EventDeskTypography.headlineLarge, color = tokens.textPrimary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Disposable / Fuel", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text("${stockState.inventory.count { it.stockType == "ONE_TIME_CONSUMABLE" }}", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Low Stock", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text("${lowStock.size}", style = EventDeskTypography.headlineLarge, color = if (lowStock.isNotEmpty()) StatusCrimson else StatusEmerald)
                                }
                            }
                        }
                    }
                    items(stockState.inventory, key = { "stk_${it.id}" }) { item ->
                        val isLow = item.stockType == "ONE_TIME_CONSUMABLE" && item.lowStockThreshold > 0 && item.totalOwnQty <= item.lowStockThreshold
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text(
                                        text = if (item.stockType == "ONE_TIME_CONSUMABLE") "In Stock: ${item.totalOwnQty} ${item.unit} (Min ${item.lowStockThreshold})"
                                        else "Own ${item.totalOwnQty} • Events Used: ${item.totalEventsUsed} • Trips: ${item.cumulativeDispatchedQty}",
                                        style = EventDeskTypography.labelSmall,
                                        color = if (isLow) StatusCrimson else tokens.textMuted
                                    )
                                }
                                if (item.totalRevenueEarned > 0.0) {
                                    CurrencyText(item.totalRevenueEarned.toLong(), privacyMasked, EventDeskTypography.labelLarge, StatusEmerald)
                                } else if (isLow) {
                                    StatusPill(label = "Low Stock", color = StatusCrimson, dotVisible = true)
                                }
                            }
                        }
                    }
                }

                ReportTab.MAINTENANCE -> {
                    item {
                        GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Tickets", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text("${filteredMaintenance.size}", style = EventDeskTypography.headlineLarge, color = tokens.textPrimary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("In Service", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    Text("${filteredMaintenance.count { it.status == "IN_SERVICE" }}", style = EventDeskTypography.headlineLarge, color = StatusAmber)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Completed Cost", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(totalMaintSpent, privacyMasked, EventDeskTypography.titleLarge, tokens.goldText)
                                }
                            }
                        }
                    }
                    items(filteredMaintenance, key = { "mnt_${it.id}" }) { rec ->
                        GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rec.itemName} (×${rec.quantity})", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("${rec.serviceType.replace('_', ' ')} • ${formatOpsDate(rec.completedDate ?: rec.sentDate)} • ${rec.status}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                CurrencyText((if (rec.actualCost > 0) rec.actualCost else rec.estimatedCost).toLong(), privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                            }
                        }
                    }
                }

                ReportTab.VENDOR_CRM -> {
                    items(filteredVendors.sortedByDescending { it.reliabilityScore }, key = { "vcrm_${it.id}" }) { v ->
                        val color = when {
                            v.reliabilityScore >= 4.2 -> StatusEmerald
                            v.reliabilityScore >= 3.0 -> StatusAmber
                            else -> StatusCrimson
                        }
                        GlassCard(cornerRadius = 16.dp, goldBorder = v.isBackupVendor, contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.vendorName, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                    Text("${v.category}${if (v.isBackupVendor) " • Backup Vendor" else ""}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                }
                                StatusPill(
                                    label = "${String.format(Locale.US, "%.1f", v.reliabilityScore)} ★ • ${v.totalDealsCount}D / ${v.totalFaultsCount}F",
                                    color = color,
                                    dotVisible = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
